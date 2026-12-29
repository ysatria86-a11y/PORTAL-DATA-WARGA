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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditAttributes
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Household
import com.example.data.model.KlasifikasiKategori
import com.example.data.model.Resident
import com.example.data.model.WargaOptions
import com.example.ui.components.EmptyDataState
import com.example.ui.components.PriorityCategoryBadgesRow
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.StatusTinggalBadge
import com.example.ui.components.formatSensitiveId
import com.example.ui.components.priorityCategoryColors
import com.example.ui.components.priorityCategoryIcon
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.FilterState

internal fun filterKlasifikasiResidents(
    residents: List<Resident>,
    kkById: Map<String, Household>,
    kkByNo: Map<String, Household>,
    filter: FilterState,
    onlyPriority: Boolean
): List<Resident> {
    val q = filter.searchQuery.trim().lowercase()
    return residents.filter { resident ->
        val matchesScope = if (filter.klasifikasiKategori != null) {
            resident.matchesKlasifikasi(filter.klasifikasiKategori)
        } else if (onlyPriority) {
            resident.hasSpecialClassification()
        } else {
            true
        }

        val linkedKk = kkById[resident.kkId] ?: kkByNo[resident.nomorKk]
        val noRumah = resident.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
        val matchesQuery = q.isEmpty() ||
            resident.namaLengkap.lowercase().contains(q) ||
            resident.nik.lowercase().contains(q) ||
            resident.nomorKk.lowercase().contains(q) ||
            noRumah.lowercase().contains(q) ||
            resident.jenisBansos.lowercase().contains(q) ||
            resident.catatanKhusus.lowercase().contains(q)

        matchesScope && matchesQuery
    }
}

@Composable
fun KlasifikasiKhususScreen(
    residents: List<Resident>,
    households: List<Household>,
    filter: FilterState,
    onlyPriority: Boolean,
    maskSensitive: Boolean,
    canEdit: Boolean = true,
    onSearchChange: (String) -> Unit,
    onCategoryToggle: (KlasifikasiKategori?) -> Unit,
    onOnlyPriorityChange: (Boolean) -> Unit,
    onClearFilters: () -> Unit,
    onToggleMask: () -> Unit,
    onManageClassification: (Resident) -> Unit,
    onViewResident: (Resident) -> Unit
) {
    val kkById = remember(households) { households.associateBy { it.id } }
    val kkByNo = remember(households) { households.associateBy { it.nomorKk } }

    val lansiaCount = remember(residents) { residents.count { it.lansia } }
    val balitaCount = remember(residents) { residents.count { it.balitaPosyandu } }
    val disabilitasCount = remember(residents) { residents.count { it.disabilitas } }
    val bansosCount = remember(residents) { residents.count { it.penerimaBansos } }
    val priorityTotalCount = remember(residents) { residents.count { it.hasSpecialClassification() } }

    val filteredResidents = remember(residents, kkById, kkByNo, filter, onlyPriority) {
        filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = filter,
            onlyPriority = onlyPriority
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("klasifikasi_lazy_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Mode Switcher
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
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.HealthAndSafety,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Klasifikasi Khusus & Posyandu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$priorityTotalCount dari ${residents.size} warga memiliki penandaan kategori prioritas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("klasifikasi_scope_toggle")
                    ) {
                        SegmentedButton(
                            selected = onlyPriority,
                            onClick = { onOnlyPriorityChange(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("Warga Prioritas ($priorityTotalCount)")
                        }
                        SegmentedButton(
                            selected = !onlyPriority,
                            onClick = { onOnlyPriorityChange(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("Tandai Semua (${residents.size})")
                        }
                    }
                }
            }
        }

        // 2x2 Summary Category Filter Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KlasifikasiSummaryTile(
                        kategori = KlasifikasiKategori.LANSIA,
                        count = lansiaCount,
                        subtitle = "Posbindu & Lansia",
                        selected = filter.klasifikasiKategori == KlasifikasiKategori.LANSIA,
                        onClick = { onCategoryToggle(KlasifikasiKategori.LANSIA) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_lansia")
                    )
                    KlasifikasiSummaryTile(
                        kategori = KlasifikasiKategori.BALITA_POSYANDU,
                        count = balitaCount,
                        subtitle = "Sasaran Posyandu",
                        selected = filter.klasifikasiKategori == KlasifikasiKategori.BALITA_POSYANDU,
                        onClick = { onCategoryToggle(KlasifikasiKategori.BALITA_POSYANDU) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_balita_posyandu")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KlasifikasiSummaryTile(
                        kategori = KlasifikasiKategori.DISABILITAS,
                        count = disabilitasCount,
                        subtitle = "Aksesibilitas Khusus",
                        selected = filter.klasifikasiKategori == KlasifikasiKategori.DISABILITAS,
                        onClick = { onCategoryToggle(KlasifikasiKategori.DISABILITAS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_disabilitas")
                    )
                    KlasifikasiSummaryTile(
                        kategori = KlasifikasiKategori.PENERIMA_BANSOS,
                        count = bansosCount,
                        subtitle = "PKH, BPNT, BLT, KIS",
                        selected = filter.klasifikasiKategori == KlasifikasiKategori.PENERIMA_BANSOS,
                        onClick = { onCategoryToggle(KlasifikasiKategori.PENERIMA_BANSOS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_penerima_bansos")
                    )
                }
            }
        }

        // Search & Filter Chips
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Cari nama warga, program bansos, atau No. Rumah...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filter.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Bersihkan pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("klasifikasi_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KlasifikasiKategori.entries.forEach { kat ->
                            FilterChip(
                                selected = filter.klasifikasiKategori == kat,
                                onClick = { onCategoryToggle(kat) },
                                label = { Text(kat.shortLabel) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        if (filter.searchQuery.isNotBlank() || filter.klasifikasiKategori != null) {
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
                        text = "Menampilkan ${filteredResidents.size} warga",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("klasifikasi_count_label")
                    )
                }
            }
        }

        if (filteredResidents.isEmpty()) {
            item {
                EmptyDataState(
                    icon = Icons.Filled.HealthAndSafety,
                    title = if (residents.isEmpty()) "Belum ada data warga" else "Tidak ada warga pada filter ini",
                    description = if (onlyPriority && residents.isNotEmpty()) {
                        "Ketuk 'Tandai Semua' di atas untuk memilih warga dan menandai kategori Lansia, Balita Posyandu, Disabilitas, atau Bansos."
                    } else {
                        "Ubah kata kunci pencarian atau pilih kategori prioritas lainnya."
                    },
                    actionLabel = if (onlyPriority && residents.isNotEmpty()) "Tampilkan Semua Warga" else null,
                    onAction = if (onlyPriority && residents.isNotEmpty()) {
                        {
                            onOnlyPriorityChange(false)
                            onClearFilters()
                        }
                    } else null
                )
            }
        } else {
            items(filteredResidents, key = { it.id.ifBlank { "${it.nik}_${it.namaLengkap}" } }) { resident ->
                val linkedKk = kkById[resident.kkId] ?: kkByNo[resident.nomorKk]
                val noRumah = resident.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
                KlasifikasiResidentCard(
                    resident = resident,
                    noRumah = noRumah,
                    maskSensitive = maskSensitive,
                    canEdit = canEdit,
                    onManageClassification = { onManageClassification(resident) },
                    onViewResident = { onViewResident(resident) }
                )
            }
        }
    }
}

@Composable
private fun KlasifikasiSummaryTile(
    kategori: KlasifikasiKategori,
    count: Int,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = priorityCategoryColors(kategori)
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) fg else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) bg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = kategori.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(9.dp),
                    color = bg,
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = priorityCategoryIcon(kategori),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KlasifikasiResidentCard(
    resident: Resident,
    noRumah: String,
    maskSensitive: Boolean,
    canEdit: Boolean,
    onManageClassification: () -> Unit,
    onViewResident: () -> Unit
) {
    Card(
        onClick = if (canEdit) onManageClassification else onViewResident,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("klasifikasi_card_${resident.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resident.namaLengkap,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Rumah ${noRumah.ifBlank { "-" }} • ${resident.statusDalamKeluarga} • ${resident.jenisKelamin}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusTinggalBadge(resident.statusTinggalEnum())
                    if (resident.sampleData) SampleTagBadge()
                }
            }

            Text(
                text = "NIK: ${formatSensitiveId(resident.nik, maskSensitive)}",
                style = MonoNumberStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            if (resident.hasSpecialClassification()) {
                PriorityCategoryBadgesRow(resident = resident)
            } else {
                Text(
                    text = "Belum ditandai sebagai warga prioritas/bansos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (resident.catatanKhusus.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = resident.catatanKhusus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewResident,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("detail_klasifikasi_${resident.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Detail")
                }
                if (canEdit) {
                    Button(
                        onClick = onManageClassification,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_klasifikasi_${resident.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.EditAttributes, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Atur Klasifikasi")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KlasifikasiKhususDialog(
    resident: Resident,
    isBusy: Boolean,
    onSave: (
        lansia: Boolean,
        balitaPosyandu: Boolean,
        disabilitas: Boolean,
        penerimaBansos: Boolean,
        jenisBansos: String,
        catatanKhusus: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var lansia by remember(resident) { mutableStateOf(resident.lansia) }
    var balitaPosyandu by remember(resident) { mutableStateOf(resident.balitaPosyandu) }
    var disabilitas by remember(resident) { mutableStateOf(resident.disabilitas) }
    var penerimaBansos by remember(resident) { mutableStateOf(resident.penerimaBansos) }
    var jenisBansos by remember(resident) { mutableStateOf(resident.jenisBansos) }
    var catatanKhusus by remember(resident) { mutableStateOf(resident.catatanKhusus) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 580.dp)
                .heightIn(max = 780.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Penandaan Klasifikasi Khusus",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${resident.namaLengkap} • Tgl Lahir: ${resident.tanggalLahir.ifBlank { "-" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClassificationSwitchRow(
                        kategori = KlasifikasiKategori.LANSIA,
                        checked = lansia,
                        onCheckedChange = { lansia = it },
                        modifier = Modifier.testTag("switch_klasifikasi_lansia")
                    )
                    ClassificationSwitchRow(
                        kategori = KlasifikasiKategori.BALITA_POSYANDU,
                        checked = balitaPosyandu,
                        onCheckedChange = { balitaPosyandu = it },
                        modifier = Modifier.testTag("switch_klasifikasi_balita")
                    )
                    ClassificationSwitchRow(
                        kategori = KlasifikasiKategori.DISABILITAS,
                        checked = disabilitas,
                        onCheckedChange = { disabilitas = it },
                        modifier = Modifier.testTag("switch_klasifikasi_disabilitas")
                    )
                    ClassificationSwitchRow(
                        kategori = KlasifikasiKategori.PENERIMA_BANSOS,
                        checked = penerimaBansos,
                        onCheckedChange = {
                            penerimaBansos = it
                            if (it && jenisBansos.isBlank()) {
                                jenisBansos = WargaOptions.jenisBansosList.first()
                            }
                        },
                        modifier = Modifier.testTag("switch_klasifikasi_bansos")
                    )

                    if (penerimaBansos) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Jenis / Program Bantuan Sosial",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WargaOptions.jenisBansosList.forEach { prog ->
                                    FilterChip(
                                        selected = jenisBansos.equals(prog, ignoreCase = true),
                                        onClick = { jenisBansos = prog },
                                        label = { Text(prog) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = jenisBansos,
                                onValueChange = { jenisBansos = it.take(60) },
                                label = { Text("Nama Program Bansos") },
                                placeholder = { Text("Contoh: PKH, BPNT, BLT, atau KLJ") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_jenis_bansos_dialog")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = catatanKhusus,
                        onValueChange = { catatanKhusus = it.take(200) },
                        label = { Text("Catatan Khusus / Posyandu") },
                        placeholder = { Text("Contoh: Posyandu Melati, butuh alat bantu jalan, atau KPM aktif") },
                        minLines = 2,
                        maxLines = 3,
                        supportingText = { Text("${catatanKhusus.length}/200") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_catatan_khusus_dialog")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onSave(
                                lansia,
                                balitaPosyandu,
                                disabilitas,
                                penerimaBansos,
                                if (penerimaBansos) jenisBansos.trim() else "",
                                catatanKhusus.trim()
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_klasifikasi_dialog_button")
                    ) {
                        Text(if (isBusy) "Menyimpan..." else "Simpan Klasifikasi")
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassificationSwitchRow(
    kategori: KlasifikasiKategori,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = priorityCategoryColors(kategori)
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (checked) bg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) fg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(10.dp),
                color = bg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = priorityCategoryIcon(kategori),
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = kategori.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = kategori.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
