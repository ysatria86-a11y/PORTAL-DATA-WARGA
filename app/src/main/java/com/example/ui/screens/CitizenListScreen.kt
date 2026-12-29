package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.Resident
import com.example.data.model.ResidentAgeUtils
import com.example.data.model.StatusTinggal
import com.example.data.model.UiState
import com.example.data.repository.WargaRepository
import com.example.ui.components.EmptyDataState
import com.example.ui.components.PriorityCategoryBadgesRow
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.StatusTinggalBadge
import com.example.ui.components.formatSensitiveId
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.FilterState
import com.example.ui.viewmodel.WargaViewModel
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Self-contained CitizenListScreen that fetches all citizen records from Firestore in real time
 * and renders them in a searchable LazyColumn list.
 */
@Composable
fun CitizenListScreen(
    currentUserId: String,
    onAddResident: () -> Unit = {},
    onViewResident: (Resident) -> Unit = {},
    onEditResident: (Resident) -> Unit = {},
    onDeleteResident: (Resident) -> Unit = {},
    onSwitchToKk: (() -> Unit)? = null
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

    val residentsState by viewModel.residentsState.collectAsStateWithLifecycle()
    val householdsState by viewModel.householdsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val maskSensitive by viewModel.maskSensitiveDigits.collectAsStateWithLifecycle()

    val households = (householdsState as? UiState.Success)?.data ?: emptyList()

    CitizenListScreen(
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
        onAddResident = onAddResident,
        onViewResident = onViewResident,
        onEditResident = onEditResident,
        onDeleteResident = onDeleteResident,
        onSwitchToKk = onSwitchToKk
    )
}

@Composable
fun CitizenListScreen(
    residentsState: UiState<List<Resident>>,
    households: List<Household>,
    filter: FilterState,
    maskSensitive: Boolean,
    canCreate: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onRetry: () -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusTinggalToggle: (StatusTinggal) -> Unit,
    onJenisKelaminToggle: (JenisKelamin) -> Unit,
    onAgeGroupClear: () -> Unit = {},
    onClearFilters: () -> Unit,
    onToggleMask: () -> Unit,
    onAddResident: () -> Unit,
    onViewResident: (Resident) -> Unit,
    onEditResident: (Resident) -> Unit,
    onDeleteResident: (Resident) -> Unit,
    onSwitchToKk: (() -> Unit)? = null
) {
    when (residentsState) {
        is UiState.Loading -> CitizenListLoadingState()
        is UiState.Error -> CitizenListErrorState(
            message = residentsState.message,
            onRetry = onRetry
        )
        is UiState.Success -> {
            val allResidents = residentsState.data
            val kkById = remember(households) { households.associateBy { it.id } }
            val kkByNo = remember(households) { households.associateBy { it.nomorKk } }
            val filteredResidents = remember(allResidents, kkById, kkByNo, filter) {
                filterCitizensList(
                    residents = allResidents,
                    kkById = kkById,
                    kkByNo = kkByNo,
                    filter = filter
                )
            }

            CitizenListContent(
                totalCount = allResidents.size,
                residents = filteredResidents,
                kkById = kkById,
                kkByNo = kkByNo,
                filter = filter,
                maskSensitive = maskSensitive,
                canCreate = canCreate,
                canEdit = canEdit,
                canDelete = canDelete,
                onSearchChange = onSearchChange,
                onStatusTinggalToggle = onStatusTinggalToggle,
                onJenisKelaminToggle = onJenisKelaminToggle,
                onAgeGroupClear = onAgeGroupClear,
                onClearFilters = onClearFilters,
                onToggleMask = onToggleMask,
                onAddResident = onAddResident,
                onViewResident = onViewResident,
                onEditResident = onEditResident,
                onDeleteResident = onDeleteResident,
                onSwitchToKk = onSwitchToKk
            )
        }
    }
}

internal fun filterCitizensList(
    residents: List<Resident>,
    kkById: Map<String, Household>,
    kkByNo: Map<String, Household>,
    filter: FilterState
): List<Resident> {
    val q = filter.searchQuery.trim().lowercase()
    return residents.filter { resident ->
        val linkedKk = kkById[resident.kkId] ?: kkByNo[resident.nomorKk]
        val noRumah = resident.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
        val matchesQuery = q.isEmpty() ||
            resident.namaLengkap.lowercase().contains(q) ||
            resident.nik.lowercase().contains(q) ||
            resident.nomorKk.lowercase().contains(q) ||
            noRumah.lowercase().contains(q)
        val matchesStatus = filter.statusTinggal == null || resident.statusTinggalEnum() == filter.statusTinggal
        val matchesJk = filter.jenisKelamin == null || resident.jenisKelaminEnum() == filter.jenisKelamin
        val matchesAge = filter.ageGroup == null ||
            ResidentAgeUtils.parseAgeYears(resident.tanggalLahir)?.let { AgeGroup.fromAge(it) == filter.ageGroup } == true
        matchesQuery && matchesStatus && matchesJk && matchesAge
    }
}

@Composable
private fun CitizenListLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(modifier = Modifier.testTag("citizen_list_loading"))
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Memuat daftar warga dari Firestore...",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Sinkronisasi data warga RT 02 RW 08",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CitizenListErrorState(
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
            text = "Gagal Memuat Daftar Warga",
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
                .testTag("citizen_list_retry_button")
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Muat Ulang")
        }
    }
}

@Composable
private fun CitizenListContent(
    totalCount: Int,
    residents: List<Resident>,
    kkById: Map<String, Household>,
    kkByNo: Map<String, Household>,
    filter: FilterState,
    maskSensitive: Boolean,
    canCreate: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    onSearchChange: (String) -> Unit,
    onStatusTinggalToggle: (StatusTinggal) -> Unit,
    onJenisKelaminToggle: (JenisKelamin) -> Unit,
    onAgeGroupClear: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleMask: () -> Unit,
    onAddResident: () -> Unit,
    onViewResident: (Resident) -> Unit,
    onEditResident: (Resident) -> Unit,
    onDeleteResident: (Resident) -> Unit,
    onSwitchToKk: (() -> Unit)?
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search & Filter Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onSwitchToKk != null) {
                    WargaKkSectionSwitch(
                        isWargaSelected = true,
                        onSelectWarga = {},
                        onSelectKk = onSwitchToKk
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Cari nama warga, NIK, atau No. Rumah...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filter.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_citizen_search_button")
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("citizen_search_input")
                    )
                    if (canCreate) {
                        Button(
                            onClick = onAddResident,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("add_warga_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah")
                        }
                    }
                }

                // Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusTinggal.entries.forEach { st ->
                        FilterChip(
                            selected = filter.statusTinggal == st,
                            onClick = { onStatusTinggalToggle(st) },
                            label = { Text(st.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    JenisKelamin.entries.forEach { jk ->
                        FilterChip(
                            selected = filter.jenisKelamin == jk,
                            onClick = { onJenisKelaminToggle(jk) },
                            label = { Text(jk.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    filter.ageGroup?.let { activeAge ->
                        FilterChip(
                            selected = true,
                            onClick = onAgeGroupClear,
                            label = { Text("Umur ${activeAge.shortRange} th ×") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    if (filter.searchQuery.isNotBlank() ||
                        filter.statusTinggal != null ||
                        filter.jenisKelamin != null ||
                        filter.ageGroup != null
                    ) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleMask,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (maskSensitive) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (maskSensitive) "Tampilkan NIK" else "Samarkan NIK",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Text(
                    text = if (filter.searchQuery.isBlank() &&
                        filter.statusTinggal == null &&
                        filter.jenisKelamin == null &&
                        filter.ageGroup == null
                    ) {
                        "Total $totalCount warga terdaftar di RT 02 RW 08"
                    } else {
                        "Menampilkan ${residents.size} dari $totalCount warga"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("citizen_count_label")
                )
            }
        }

        if (residents.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("citizen_lazy_list"),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    EmptyDataState(
                        icon = Icons.Filled.PersonSearch,
                        title = if (totalCount == 0) "Belum ada data warga" else "Tidak ada warga bernama cocok",
                        description = if (totalCount == 0) {
                            "Tambahkan data warga baru RT 02 RW 08 untuk mulai mencatat biodata penduduk."
                        } else {
                            "Ubah kata kunci pencarian nama/NIK/filter atau tambahkan data warga baru."
                        },
                        actionLabel = if (canCreate) "Tambah Warga Baru" else null,
                        onAction = if (canCreate) onAddResident else null
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideTable = maxWidth >= 720.dp
                if (isWideTable) {
                    CitizenTableLazyList(
                        residents = residents,
                        kkById = kkById,
                        kkByNo = kkByNo,
                        maskSensitive = maskSensitive,
                        canEdit = canEdit,
                        canDelete = canDelete,
                        onView = onViewResident,
                        onEdit = onEditResident,
                        onDelete = onDeleteResident
                    )
                } else {
                    CitizenCardLazyList(
                        residents = residents,
                        kkById = kkById,
                        kkByNo = kkByNo,
                        maskSensitive = maskSensitive,
                        canEdit = canEdit,
                        canDelete = canDelete,
                        onView = onViewResident,
                        onEdit = onEditResident,
                        onDelete = onDeleteResident
                    )
                }
            }
        }
    }
}

@Composable
private fun CitizenCardLazyList(
    residents: List<Resident>,
    kkById: Map<String, Household>,
    kkByNo: Map<String, Household>,
    maskSensitive: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    onView: (Resident) -> Unit,
    onEdit: (Resident) -> Unit,
    onDelete: (Resident) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("citizen_lazy_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(residents, key = { it.id.ifBlank { "${it.nik}_${it.namaLengkap}" } }) { r ->
            val linkedKk = kkById[r.kkId] ?: kkByNo[r.nomorKk]
            val noRumah = r.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
            Card(
                onClick = { onView(r) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.testTag("citizen_card_${r.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = r.namaLengkap,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${r.statusDalamKeluarga} • ${r.jenisKelamin}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusTinggalBadge(r.statusTinggalEnum())
                            if (r.sampleData) SampleTagBadge()
                        }
                    }

                    if (r.hasSpecialClassification()) {
                        PriorityCategoryBadgesRow(resident = r)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("NIK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatSensitiveId(r.nik, maskSensitive), style = MonoNumberStyle)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("No. Rumah", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = noRumah.ifBlank { "-" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "KK: ${formatSensitiveId(r.nomorKk, maskSensitive)}",
                            style = MonoNumberStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { onView(r) }) {
                                Icon(Icons.Filled.Info, contentDescription = "Lihat detail ${r.namaLengkap}")
                            }
                            if (canEdit) {
                                IconButton(onClick = { onEdit(r) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${r.namaLengkap}")
                                }
                            }
                            if (canDelete) {
                                IconButton(onClick = { onDelete(r) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus ${r.namaLengkap}",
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
}

@Composable
private fun CitizenTableLazyList(
    residents: List<Resident>,
    kkById: Map<String, Household>,
    kkByNo: Map<String, Household>,
    maskSensitive: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    onView: (Resident) -> Unit,
    onEdit: (Resident) -> Unit,
    onDelete: (Resident) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("citizen_lazy_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Nama Lengkap", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.5f))
                Text("NIK", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.3f))
                Text("No. KK", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.3f))
                Text("Rumah", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.6f))
                Text("JK", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.7f))
                Text("Status", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.8f))
                Text("Aksi", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(144.dp))
            }
        }

        items(residents, key = { it.id.ifBlank { "${it.nik}_${it.namaLengkap}" } }) { r ->
            val linkedKk = kkById[r.kkId] ?: kkByNo[r.nomorKk]
            val noRumah = r.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
            Surface(
                onClick = { onView(r) },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.testTag("citizen_row_${r.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.5f)) {
                        Text(r.namaLengkap, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(r.statusDalamKeluarga, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatSensitiveId(r.nik, maskSensitive), style = MonoNumberStyle, modifier = Modifier.weight(1.3f))
                    Text(formatSensitiveId(r.nomorKk, maskSensitive), style = MonoNumberStyle, modifier = Modifier.weight(1.3f))
                    Text(noRumah.ifBlank { "-" }, modifier = Modifier.weight(0.6f))
                    Text(if (r.jenisKelamin == "Laki-laki") "L" else "P", modifier = Modifier.weight(0.7f))
                    Row(modifier = Modifier.weight(0.8f), verticalAlignment = Alignment.CenterVertically) {
                        StatusTinggalBadge(r.statusTinggalEnum())
                    }
                    Row(modifier = Modifier.width(144.dp)) {
                        IconButton(onClick = { onView(r) }) {
                            Icon(Icons.Filled.Info, contentDescription = "Detail ${r.namaLengkap}")
                        }
                        if (canEdit) {
                            IconButton(onClick = { onEdit(r) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit ${r.namaLengkap}")
                            }
                        }
                        if (canDelete) {
                            IconButton(onClick = { onDelete(r) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus ${r.namaLengkap}", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WargaKkSectionSwitch(
    isWargaSelected: Boolean,
    onSelectWarga: () -> Unit,
    onSelectKk: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onSelectWarga,
                shape = RoundedCornerShape(10.dp),
                color = if (isWargaSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("switch_tab_warga")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = if (isWargaSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Daftar Warga",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isWargaSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isWargaSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = onSelectKk,
                shape = RoundedCornerShape(10.dp),
                color = if (!isWargaSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("switch_tab_kk")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.HomeWork,
                        contentDescription = null,
                        tint = if (!isWargaSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kartu Keluarga",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (!isWargaSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isWargaSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
