package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Household
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.ui.components.EmptyDataState
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.StatusRumahBadge
import com.example.ui.components.formatSensitiveId
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.FilterState

@Composable
fun KkScreen(
    households: List<Household>,
    allResidents: List<Resident>,
    filter: FilterState,
    maskSensitive: Boolean,
    canCreate: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onSearchChange: (String) -> Unit,
    onStatusRumahToggle: (StatusRumah) -> Unit,
    onClearFilters: () -> Unit,
    onAddKk: () -> Unit,
    onViewKk: (Household) -> Unit,
    onEditKk: (Household) -> Unit,
    onDeleteKk: (Household) -> Unit,
    onSwitchToWarga: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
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
                if (onSwitchToWarga != null) {
                    WargaKkSectionSwitch(
                        isWargaSelected = false,
                        onSelectWarga = onSwitchToWarga,
                        onSelectKk = {}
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
                        placeholder = { Text("Cari No. KK, Kepala Keluarga, atau No. Rumah...") },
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
                            .weight(1f)
                            .testTag("search_kk_input")
                    )
                    if (canCreate) {
                        Button(
                            onClick = onAddKk,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("add_kk_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.AddHome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah")
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusRumah.entries.forEach { st ->
                        FilterChip(
                            selected = filter.statusRumah == st,
                            onClick = { onStatusRumahToggle(st) },
                            label = { Text(st.label) },
                            modifier = Modifier.height(40.dp)
                        )
                    }
                    if (filter.searchQuery.isNotBlank() || filter.statusRumah != null) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset")
                        }
                    }
                }

                Text(
                    text = "Menampilkan ${households.size} Kartu Keluarga",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (households.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    EmptyDataState(
                        icon = Icons.Filled.HomeWork,
                        title = "Belum ada data Kartu Keluarga",
                        description = "Tambahkan KK baru atau ubah kata kunci pencarian untuk melihat daftar KK RT 02 RW 08.",
                        actionLabel = if (canCreate) "Tambah KK Baru" else null,
                        onAction = if (canCreate) onAddKk else null
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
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
                                Text("Kepala Keluarga", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.4f))
                                Text("Nomor KK", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.3f))
                                Text("No. Rumah & Alamat", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.4f))
                                Text("Anggota", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.6f))
                                Text("Status Rumah", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.9f))
                                Text("Aksi", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(144.dp))
                            }
                        }
                        items(households, key = { it.id }) { kk ->
                            val memberCount = allResidents.count {
                                (it.kkId.isNotBlank() && it.kkId == kk.id) || it.nomorKk == kk.nomorKk
                            }
                            Surface(
                                onClick = { onViewKk(kk) },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = kk.kepalaKeluarga,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    Text(
                                        text = formatSensitiveId(kk.nomorKk, maskSensitive),
                                        style = MonoNumberStyle,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    Column(modifier = Modifier.weight(1.4f)) {
                                        Text("Rumah ${kk.nomorRumah}", fontWeight = FontWeight.Medium)
                                        Text(
                                            text = kk.alamat,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text("$memberCount org", modifier = Modifier.weight(0.6f))
                                    Row(modifier = Modifier.weight(0.9f)) {
                                        StatusRumahBadge(kk.statusRumahEnum())
                                    }
                                    Row(modifier = Modifier.width(144.dp)) {
                                        IconButton(onClick = { onViewKk(kk) }) {
                                            Icon(Icons.Filled.Info, contentDescription = "Detail")
                                        }
                                        if (canEdit) {
                                            IconButton(onClick = { onEditKk(kk) }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit")
                                            }
                                        }
                                        if (canDelete) {
                                            IconButton(onClick = { onDeleteKk(kk) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(households, key = { it.id }) { kk ->
                            val memberCount = allResidents.count {
                                (it.kkId.isNotBlank() && it.kkId == kk.id) || it.nomorKk == kk.nomorKk
                            }
                            Card(
                                onClick = { onViewKk(kk) },
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                                text = kk.kepalaKeluarga,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = formatSensitiveId(kk.nomorKk, maskSensitive),
                                                style = MonoNumberStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            StatusRumahBadge(kk.statusRumahEnum())
                                            if (kk.sampleData) SampleTagBadge()
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Text(
                                        text = "No. Rumah ${kk.nomorRumah} • ${kk.alamat}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "$memberCount Anggota Keluarga",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { onViewKk(kk) }) {
                                                Icon(Icons.Filled.Info, contentDescription = "Detail KK ${kk.kepalaKeluarga}")
                                            }
                                            if (canEdit) {
                                                IconButton(onClick = { onEditKk(kk) }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit KK ${kk.kepalaKeluarga}")
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = { onDeleteKk(kk) }) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = "Hapus KK ${kk.kepalaKeluarga}",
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
            }
        }
    }
}
