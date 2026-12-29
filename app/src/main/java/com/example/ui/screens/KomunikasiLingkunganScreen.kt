package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ActiveRbacSession
import com.example.data.model.AgendaRsvp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.CitizenComplaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.RbacPermission
import com.example.data.model.UiState
import com.example.ui.components.ComplaintFormDialog
import com.example.ui.components.ComplaintRespondDialog
import com.example.ui.components.EmptyDataState
import com.example.ui.components.SampleTagBadge
import com.example.ui.viewmodel.FilterState

internal fun filterAnnouncementsList(
    announcements: List<Announcement>,
    query: String,
    category: AnnouncementCategory?
): List<Announcement> {
    val q = query.trim().lowercase()
    return announcements.filter { item ->
        val matchesCategory = category == null || item.kategoriEnum() == category
        val matchesQuery = q.isEmpty() ||
            item.judul.lowercase().contains(q) ||
            item.isi.lowercase().contains(q) ||
            item.lokasi.lowercase().contains(q) ||
            item.tanggalAgenda.lowercase().contains(q) ||
            item.penanggungJawab.lowercase().contains(q) ||
            item.kategoriEnum().label.lowercase().contains(q)
        matchesCategory && matchesQuery
    }
}

private data class EmergencyHelpline(
    val number: String,
    val label: String
)

private val NationalEmergencyHelplines = listOf(
    EmergencyHelpline("112", "Darurat 112"),
    EmergencyHelpline("110", "Polisi 110"),
    EmergencyHelpline("113", "Damkar 113"),
    EmergencyHelpline("119", "Ambulans 119")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KomunikasiLingkunganScreen(
    announcementsState: UiState<List<Announcement>>,
    filter: FilterState,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryToggle: (AnnouncementCategory?) -> Unit,
    onClearFilters: () -> Unit,
    onAddAnnouncement: () -> Unit,
    onEditAnnouncement: (Announcement) -> Unit,
    onTogglePin: (Announcement) -> Unit,
    onDeleteAnnouncement: (Announcement) -> Unit,
    onLoadSampleAnnouncements: () -> Unit,
    onNotify: (String) -> Unit,
    complaintsState: UiState<List<CitizenComplaint>> = UiState.Success(emptyList()),
    agendaRsvps: List<AgendaRsvp> = emptyList(),
    activeSession: ActiveRbacSession = ActiveRbacSession(),
    onToggleAgendaRsvp: (Announcement) -> Unit = {},
    onSaveComplaint: (CitizenComplaint, () -> Unit) -> Unit = { _, done -> done() },
    onDeleteComplaint: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Papan Info & Agenda, 1 = Pengaduan Warga
    var showComplaintForm by remember { mutableStateOf(false) }
    var respondingComplaint by remember { mutableStateOf<CitizenComplaint?>(null) }

    val canCreateAnnouncement = activeSession.hasPermission(RbacPermission.CREATE_DATA)
    val canEditAnnouncement = activeSession.hasPermission(RbacPermission.EDIT_DATA)
    val canDeleteAnnouncement = activeSession.hasPermission(RbacPermission.DELETE_DATA)
    val canJoinAgenda = activeSession.hasPermission(RbacPermission.JOIN_AGENDA)
    val canSubmitComplaint = activeSession.hasPermission(RbacPermission.SUBMIT_COMPLAINT)
    val canRespondComplaint = activeSession.hasPermission(RbacPermission.EDIT_DATA)
    val canDeleteComplaint = activeSession.hasPermission(RbacPermission.DELETE_DATA)

    val complaintsList = (complaintsState as? UiState.Success)?.data ?: emptyList()

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("Info & Agenda RT", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("komunikasi_tab_info")
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("Pengaduan (${complaintsList.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("komunikasi_tab_pengaduan")
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (selectedSubTab == 1) {
            PengaduanWargaSection(
                complaintsState = complaintsState,
                canSubmitComplaint = canSubmitComplaint,
                canRespondComplaint = canRespondComplaint,
                canDeleteComplaint = canDeleteComplaint,
                isBusy = isBusy,
                onOpenComplaintForm = { showComplaintForm = true },
                onRespondComplaint = { respondingComplaint = it },
                onDeleteComplaint = { onDeleteComplaint(it.id) }
            )
        } else {
            when (announcementsState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.testTag("komunikasi_loading_indicator"))
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Memuat papan info & agenda RT 02...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is UiState.Error -> {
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
                            text = "Gagal Memuat Papan Informasi RT",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = announcementsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRetry,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("komunikasi_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Muat Ulang")
                        }
                    }
                }
                is UiState.Success -> {
                    val announcements = announcementsState.data
                    val filtered = remember(announcements, filter.searchQuery, filter.announcementCategory) {
                        filterAnnouncementsList(
                            announcements = announcements,
                            query = filter.searchQuery,
                            category = filter.announcementCategory
                        )
                    }
                    val emergencyItems = remember(announcements) {
                        announcements.filter { it.kategoriEnum() == AnnouncementCategory.DARURAT }
                    }
                    val categoryCounts = remember(announcements) {
                        AnnouncementCategory.entries.associateWith { cat ->
                            announcements.count { it.kategoriEnum() == cat }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("komunikasi_lazy_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header card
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(46.dp),
                                            shape = RoundedCornerShape(13.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Campaign,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Komunikasi & Layanan Lingkungan",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Papan informasi digital & agenda kegiatan RT 02 RW 08 (${announcements.size} info aktif)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (canCreateAnnouncement) {
                                        Button(
                                            onClick = onAddAnnouncement,
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("add_announcement_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Buat Pengumuman / Agenda Baru")
                                        }
                                    } else if (canSubmitComplaint) {
                                        OutlinedButton(
                                            onClick = { showComplaintForm = true },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("quick_open_complaint_dialog"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Sampaikan Pengaduan Lingkungan")
                                        }
                                    }
                                }
                            }
                        }

                // Active emergency alert callout if any Info Darurat exists
                if (emergencyItems.isNotEmpty()) {
                    item {
                        val topEmergency = emergencyItems.first()
                        Surface(
                            onClick = { onCategoryToggle(AnnouncementCategory.DARURAT) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emergency_callout_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Peringatan Darurat",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "INFO DARURAT AKTIF (${emergencyItems.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = topEmergency.judul,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    if (topEmergency.lokasi.isNotBlank() || topEmergency.waktuAgenda.isNotBlank()) {
                                        Text(
                                            text = listOf(topEmergency.waktuAgenda, topEmergency.lokasi)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Emergency Service Dial Strip (Official National Numbers 112/110/113/119)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Saluran Cepat Kondisi Darurat",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NationalEmergencyHelplines.forEach { helpline ->
                                    OutlinedButton(
                                        onClick = { launchDialer(context, helpline.number, onNotify) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("emergency_dial_${helpline.number}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(helpline.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Search bar & Category filter chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = filter.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("announcement_search_field"),
                            label = { Text("Cari Pengumuman, Agenda, atau Lokasi") },
                            placeholder = { Text("Misal: kerja bakti, posyandu, fogging, rapat...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (filter.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = filter.announcementCategory == null,
                                onClick = { onCategoryToggle(null) },
                                label = { Text("Semua (${announcements.size})") },
                                modifier = Modifier.testTag("chip_kategori_semua")
                            )
                            AnnouncementCategory.entries.forEach { cat ->
                                val count = categoryCounts[cat] ?: 0
                                FilterChip(
                                    selected = filter.announcementCategory == cat,
                                    onClick = { onCategoryToggle(cat) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = announcementCategoryIcon(cat),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("${cat.shortLabel} ($count)") },
                                    modifier = Modifier.testTag("chip_kategori_${cat.name.lowercase()}")
                                )
                            }
                        }

                        if (filter.searchQuery.isNotBlank() || filter.announcementCategory != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Menampilkan ${filtered.size} dari ${announcements.size} pengumuman",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onClearFilters) {
                                    Text("Reset Filter")
                                }
                            }
                        }
                    }
                }

                if (announcements.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EmptyDataState(
                                icon = Icons.Filled.Campaign,
                                title = "Belum Ada Pengumuman atau Agenda RT",
                                description = if (canCreateAnnouncement) {
                                    "Buat pengumuman kerja bakti, jadwal posyandu, rapat RT, atau info darurat agar seluruh pengurus & warga terinformasi."
                                } else {
                                    "Belum ada pengumuman atau agenda RT yang dipublikasikan oleh pengurus."
                                },
                                actionLabel = if (canCreateAnnouncement) "Buat Info Pertama" else null,
                                onAction = if (canCreateAnnouncement) onAddAnnouncement else null
                            )
                            if (canCreateAnnouncement) {
                                OutlinedButton(
                                    onClick = onLoadSampleAnnouncements,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("load_sample_announcements_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Muat Contoh Agenda RT 02")
                                }
                            }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        EmptyDataState(
                            icon = Icons.Filled.Search,
                            title = "Tidak Ada Pengumuman yang Cocok",
                            description = "Coba ubah kata kunci pencarian atau pilih kategori pengumuman lain.",
                            actionLabel = "Reset Filter",
                            onAction = onClearFilters
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val itemRsvps = agendaRsvps.filter { it.announcementId == item.id }
                        val hasJoined = itemRsvps.any {
                            it.participantEmail.equals(activeSession.email, ignoreCase = true)
                        }
                        AnnouncementCard(
                            announcement = item,
                            canPin = canEditAnnouncement,
                            canEdit = canEditAnnouncement,
                            canDelete = canDeleteAnnouncement,
                            canJoinAgenda = canJoinAgenda,
                            rsvpCount = itemRsvps.size,
                            hasJoinedAgenda = hasJoined,
                            onToggleAgendaRsvp = { onToggleAgendaRsvp(item) },
                            onTogglePin = { onTogglePin(item) },
                            onShare = { shareAnnouncementText(context, item, onNotify) },
                            onEdit = { onEditAnnouncement(item) },
                            onDelete = { onDeleteAnnouncement(item) }
                        )
                    }
                }
            }
        }
        }
        }
    }

    if (showComplaintForm) {
        ComplaintFormDialog(
            defaultReporterName = activeSession.fullName,
            defaultReporterEmail = activeSession.email,
            isBusy = isBusy,
            onSubmit = { complaint ->
                onSaveComplaint(complaint) { showComplaintForm = false }
            },
            onDismiss = { showComplaintForm = false }
        )
    }

    respondingComplaint?.let { target ->
        ComplaintRespondDialog(
            complaint = target,
            isBusy = isBusy,
            onSaveResponse = { updated ->
                onSaveComplaint(updated) { respondingComplaint = null }
            },
            onDismiss = { respondingComplaint = null }
        )
    }
}

@Composable
private fun AnnouncementCard(
    announcement: Announcement,
    canPin: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    canJoinAgenda: Boolean = true,
    rsvpCount: Int = 0,
    hasJoinedAgenda: Boolean = false,
    onToggleAgendaRsvp: () -> Unit = {},
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = announcement.kategoriEnum()
    val (badgeBg, badgeFg) = announcementCategoryColors(category)
    val isEmergency = category == AnnouncementCategory.DARURAT

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("announcement_card_${announcement.id}"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isEmergency || announcement.pinned) 1.5.dp else 1.dp,
            color = when {
                isEmergency -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                announcement.pinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = announcementCategoryIcon(category),
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg
                            )
                        }
                    }

                    if (announcement.pinned) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = "Disematkan",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Disematkan",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (announcement.sampleData) {
                        SampleTagBadge()
                    }
                }
            }

            Text(
                text = announcement.judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = announcement.isi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (announcement.tanggalAgenda.isNotBlank() ||
                announcement.waktuAgenda.isNotBlank() ||
                announcement.lokasi.isNotBlank() ||
                announcement.penanggungJawab.isNotBlank()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (announcement.tanggalAgenda.isNotBlank() || announcement.waktuAgenda.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (announcement.tanggalAgenda.isNotBlank()) {
                                        Icons.Filled.CalendarMonth
                                    } else {
                                        Icons.Filled.Schedule
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = listOf(announcement.tanggalAgenda, announcement.waktuAgenda)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (announcement.lokasi.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = announcement.lokasi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (announcement.penanggungJawab.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "PJ: ${announcement.penanggungJawab}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (canJoinAgenda) {
                        if (hasJoinedAgenda) {
                            Button(
                                onClick = onToggleAgendaRsvp,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("join_agenda_${announcement.id}"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ikut ($rsvpCount)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onToggleAgendaRsvp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("join_agenda_${announcement.id}"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (rsvpCount > 0) "Ikut Agenda ($rsvpCount)" else "Ikut Agenda")
                            }
                        }
                    }

                    if (canPin) {
                        TextButton(
                            onClick = onTogglePin,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pin_announcement_${announcement.id}")
                        ) {
                            Icon(
                                imageVector = if (announcement.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (announcement.pinned) "Lepas Pin" else "Sematkan")
                        }
                    }

                    TextButton(
                        onClick = onShare,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("share_announcement_${announcement.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagikan")
                    }
                }

                Row {
                    if (canEdit) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_announcement_${announcement.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit pengumuman ${announcement.judul}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_announcement_${announcement.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Hapus pengumuman ${announcement.judul}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PengaduanWargaSection(
    complaintsState: UiState<List<CitizenComplaint>>,
    canSubmitComplaint: Boolean,
    canRespondComplaint: Boolean,
    canDeleteComplaint: Boolean,
    isBusy: Boolean,
    onOpenComplaintForm: () -> Unit,
    onRespondComplaint: (CitizenComplaint) -> Unit,
    onDeleteComplaint: (CitizenComplaint) -> Unit
) {
    when (complaintsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(complaintsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val complaints = complaintsState.data
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pengaduan_warga_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Layanan Pengaduan & Aspirasi Warga",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Sampaikan keluhan kebersihan, keamanan, atau fasilitas RT dan pantau status penanganannya.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (canSubmitComplaint) {
                                Button(
                                    onClick = onOpenComplaintForm,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("create_complaint_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sampaikan Pengaduan Baru")
                                }
                            }
                        }
                    }
                }

                if (complaints.isEmpty()) {
                    item {
                        EmptyDataState(
                            icon = Icons.Filled.ReportProblem,
                            title = "Belum Ada Pengaduan Warga",
                            description = "Keluhan atau usulan perbaikan lingkungan dari warga akan tampil di sini beserta tanggapan pengurus RT.",
                            actionLabel = if (canSubmitComplaint) "Buat Pengaduan" else null,
                            onAction = if (canSubmitComplaint) onOpenComplaintForm else null
                        )
                    }
                } else {
                    items(complaints, key = { it.id }) { item ->
                        val status = item.statusEnum()
                        val (stBg, stFg) = when (status) {
                            ComplaintStatus.MENUNGGU -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                            ComplaintStatus.DIPROSES -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            ComplaintStatus.SELESAI -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = item.kategori,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(color = stBg, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = stFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(item.judul, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(item.deskripsi, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Pelapor: ${item.reporterName} • ${item.tanggalLapor}" +
                                        if (item.lokasi.isNotBlank()) " • ${item.lokasi}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.tanggapanPengurus.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Tanggapan Pengurus: ${item.tanggapanPengurus}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                if (canRespondComplaint || canDeleteComplaint) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (canRespondComplaint) {
                                            OutlinedButton(
                                                onClick = { onRespondComplaint(item) },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Tindak Lanjuti")
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(1.dp))
                                        }
                                        if (canDeleteComplaint) {
                                            IconButton(
                                                onClick = { onDeleteComplaint(item) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Hapus pengaduan", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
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
fun AnnouncementFormDialog(
    initial: Announcement?,
    isBusy: Boolean,
    onSave: (Announcement) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)

    val isEdit = initial != null && initial.id.isNotBlank()
    var judul by remember(initial) { mutableStateOf(initial?.judul ?: "") }
    var isi by remember(initial) { mutableStateOf(initial?.isi ?: "") }
    var selectedCategory by remember(initial) {
        mutableStateOf(initial?.kategoriEnum() ?: AnnouncementCategory.KERJA_BAKTI)
    }
    var tanggalAgenda by remember(initial) { mutableStateOf(initial?.tanggalAgenda ?: "") }
    var waktuAgenda by remember(initial) { mutableStateOf(initial?.waktuAgenda ?: "") }
    var lokasi by remember(initial) { mutableStateOf(initial?.lokasi ?: "") }
    var penanggungJawab by remember(initial) { mutableStateOf(initial?.penanggungJawab ?: "") }
    var pinned by remember(initial) { mutableStateOf(initial?.pinned ?: false) }

    var judulError by remember { mutableStateOf<String?>(null) }
    var isiError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEdit) "Edit Pengumuman / Agenda" else "Buat Pengumuman / Agenda",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Papan Informasi Digital RT 02 RW 08",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isEdit) {
                        Text(
                            text = "Templat Cepat Pengurus RT:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedCategory = AnnouncementCategory.KERJA_BAKTI
                                    judul = "Kerja Bakti Minggu Bersih RT 02"
                                    isi = "Dimohon partisipasi warga RT 02 RW 08 membersihkan selokan dan area gang masing-masing."
                                    waktuAgenda = "07:00 - 10:00 WIB"
                                    lokasi = "Lingkungan RT 02 RW 08"
                                    penanggungJawab = "Seksi Kebersihan RT 02"
                                    judulError = null
                                    isiError = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Kerja Bakti")
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedCategory = AnnouncementCategory.POSYANDU
                                    judul = "Jadwal Posyandu Balita & Posbindu Lansia"
                                    isi = "Penimbangan balita, pemberian vitamin, imunisasi, dan cek kesehatan lansia. Harap membawa buku KIA/KMS."
                                    waktuAgenda = "08:30 - 11:30 WIB"
                                    lokasi = "Balai Posyandu Melati RW 08"
                                    penanggungJawab = "Kader Posyandu RW 08"
                                    judulError = null
                                    isiError = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Posyandu")
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedCategory = AnnouncementCategory.RAPAT_RT
                                    judul = "Undangan Rapat Warga RT 02"
                                    isi = "Pembahasan laporan kas RT, jadwal ronda malam, dan agenda kegiatan warga bulan depan."
                                    waktuAgenda = "19:30 - 21:30 WIB"
                                    lokasi = "Balai Pertemuan RT 02"
                                    penanggungJawab = "Ketua & Sekretaris RT 02"
                                    judulError = null
                                    isiError = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Rapat RT")
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedCategory = AnnouncementCategory.DARURAT
                                    judul = "Peringatan Info Darurat Lingkungan"
                                    isi = "Mohon kewaspadaan warga terkait kondisi darurat di wilayah RT 02 RW 08. Hubungi pengurus RT jika butuh bantuan segera."
                                    waktuAgenda = "Segera / 24 Jam"
                                    lokasi = "Wilayah RT 02 RW 08"
                                    penanggungJawab = "Seksi Keamanan RT 02"
                                    pinned = true
                                    judulError = null
                                    isiError = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Info Darurat")
                            }
                        }
                    }

                    Text(
                        text = "Kategori Informasi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnnouncementCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                leadingIcon = {
                                    Icon(
                                        imageVector = announcementCategoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = judul,
                        onValueChange = {
                            if (it.length <= 120) {
                                judul = it
                                judulError = null
                            }
                        },
                        label = { Text("Judul Pengumuman / Agenda *") },
                        placeholder = { Text("Contoh: Kerja Bakti Pembersihan Saluran Air") },
                        isError = judulError != null,
                        supportingText = {
                            Text(judulError ?: "${judul.length}/120 karakter")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_judul_input")
                    )

                    OutlinedTextField(
                        value = isi,
                        onValueChange = {
                            if (it.length <= 600) {
                                isi = it
                                isiError = null
                            }
                        },
                        label = { Text("Isi Pengumuman / Detail Kegiatan *") },
                        placeholder = { Text("Tuliskan informasi lengkap, perlengkapan yang perlu dibawa, atau himbauan...") },
                        isError = isiError != null,
                        supportingText = {
                            Text(isiError ?: "${isi.length}/600 karakter")
                        },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_isi_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = tanggalAgenda,
                            onValueChange = { if (it.length <= 40) tanggalAgenda = it },
                            label = { Text("Tanggal Agenda") },
                            placeholder = { Text("Minggu, 08 Des 2026") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("announcement_tanggal_input")
                        )
                        OutlinedTextField(
                            value = waktuAgenda,
                            onValueChange = { if (it.length <= 30) waktuAgenda = it },
                            label = { Text("Waktu") },
                            placeholder = { Text("07:00 WIB") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("announcement_waktu_input")
                        )
                    }

                    OutlinedTextField(
                        value = lokasi,
                        onValueChange = { if (it.length <= 120) lokasi = it },
                        label = { Text("Lokasi Kegiatan") },
                        placeholder = { Text("Contoh: Balai RT 02 / Posyandu Melati RW 08") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_lokasi_input")
                    )

                    OutlinedTextField(
                        value = penanggungJawab,
                        onValueChange = { if (it.length <= 80) penanggungJawab = it },
                        label = { Text("Penanggung Jawab / Koordinator") },
                        placeholder = { Text("Contoh: Pengurus RT 02 / Kader Posyandu") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_pj_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sematkan di Paling Atas",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tampilkan sebagai prioritas utama di papan info & Beranda",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = pinned,
                                onCheckedChange = { pinned = it },
                                modifier = Modifier.testTag("announcement_pinned_switch")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val trimmedJudul = judul.trim()
                            val trimmedIsi = isi.trim()
                            var valid = true
                            if (trimmedJudul.isEmpty()) {
                                judulError = "Judul pengumuman wajib diisi"
                                valid = false
                            }
                            if (trimmedIsi.isEmpty()) {
                                isiError = "Isi pengumuman wajib diisi"
                                valid = false
                            }
                            if (valid) {
                                onSave(
                                    Announcement(
                                        id = initial?.id ?: "",
                                        userId = initial?.userId ?: "",
                                        judul = trimmedJudul,
                                        isi = trimmedIsi,
                                        kategori = selectedCategory.label,
                                        tanggalAgenda = tanggalAgenda.trim(),
                                        waktuAgenda = waktuAgenda.trim(),
                                        lokasi = lokasi.trim(),
                                        penanggungJawab = penanggungJawab.trim(),
                                        pinned = pinned,
                                        sampleData = false
                                    )
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_announcement_button")
                    ) {
                        Text(if (isEdit) "Simpan Perubahan" else "Publikasikan")
                    }
                }
            }
        }
    }
}

@Composable
fun announcementCategoryColors(category: AnnouncementCategory): Pair<Color, Color> = when (category) {
    AnnouncementCategory.DARURAT ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    AnnouncementCategory.POSYANDU ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    AnnouncementCategory.KERJA_BAKTI ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    AnnouncementCategory.RAPAT_RT ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    AnnouncementCategory.UMUM ->
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

fun announcementCategoryIcon(category: AnnouncementCategory): ImageVector = when (category) {
    AnnouncementCategory.KERJA_BAKTI -> Icons.Filled.CleaningServices
    AnnouncementCategory.RAPAT_RT -> Icons.Filled.Groups
    AnnouncementCategory.POSYANDU -> Icons.Filled.LocalHospital
    AnnouncementCategory.DARURAT -> Icons.Filled.Warning
    AnnouncementCategory.UMUM -> Icons.Filled.Campaign
}

private fun shareAnnouncementText(
    context: Context,
    announcement: Announcement,
    onNotify: (String) -> Unit
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, announcement.judul)
        putExtra(Intent.EXTRA_TEXT, announcement.toShareText())
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Pengumuman RT 02"))
    } catch (_: ActivityNotFoundException) {
        onNotify("Tidak ada aplikasi berbagi teks yang tersedia di perangkat ini.")
    }
}

private fun launchDialer(
    context: Context,
    phoneNumber: String,
    onNotify: (String) -> Unit
) {
    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
    try {
        context.startActivity(dialIntent)
    } catch (_: ActivityNotFoundException) {
        onNotify("Aplikasi telepon tidak tersedia di perangkat ini. Hubungi $phoneNumber.")
    }
}
