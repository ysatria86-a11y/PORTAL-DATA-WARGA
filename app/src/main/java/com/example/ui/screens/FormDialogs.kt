package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Household
import com.example.data.model.Resident
import com.example.ui.components.DataEntryFormDialog
import com.example.ui.components.DetailFieldRow
import com.example.ui.components.EntryFormMode
import com.example.ui.components.PriorityCategoryBadgesRow
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.StatusRumahBadge
import com.example.ui.components.StatusTinggalBadge
import com.example.ui.components.formatSensitiveId

@Composable
fun HouseholdFormDialog(
    initial: Household?,
    existingHouseholds: List<Household> = emptyList(),
    existingResidents: List<Resident> = emptyList(),
    isBusy: Boolean,
    onSave: (Household) -> Unit,
    onSaveResident: (Resident) -> Unit = {},
    onDismiss: () -> Unit
) {
    DataEntryFormDialog(
        initialMode = EntryFormMode.HOUSEHOLD,
        allowModeSwitch = initial == null,
        initialHousehold = initial,
        existingHouseholds = existingHouseholds,
        existingResidents = existingResidents,
        isBusy = isBusy,
        onSaveHousehold = onSave,
        onSaveResident = onSaveResident,
        onDismiss = onDismiss
    )
}

@Composable
fun ResidentFormDialog(
    initial: Resident?,
    preselectedKk: Household?,
    households: List<Household>,
    existingResidents: List<Resident> = emptyList(),
    isBusy: Boolean,
    onSave: (Resident) -> Unit,
    onSaveHousehold: (Household) -> Unit = {},
    onDismiss: () -> Unit
) {
    DataEntryFormDialog(
        initialMode = EntryFormMode.CITIZEN,
        allowModeSwitch = initial == null && preselectedKk == null,
        initialResident = initial,
        preselectedKk = preselectedKk,
        existingHouseholds = households,
        existingResidents = existingResidents,
        isBusy = isBusy,
        onSaveHousehold = onSaveHousehold,
        onSaveResident = onSave,
        onDismiss = onDismiss
    )
}

@Composable
fun HouseholdDetailDialog(
    household: Household,
    members: List<Resident>,
    maskSensitive: Boolean,
    canAddMember: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onAddMember: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMemberClick: (Resident) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 600.dp)
                .heightIn(max = 760.dp),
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
                            text = "Detail Kartu Keluarga",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            StatusRumahBadge(household.statusRumahEnum())
                            if (household.sampleData) SampleTagBadge()
                        }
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailFieldRow("Nomor KK", formatSensitiveId(household.nomorKk, maskSensitive), isMono = true)
                    DetailFieldRow("Kepala Keluarga", household.kepalaKeluarga)
                    DetailFieldRow("Nomor Rumah", household.nomorRumah)
                    DetailFieldRow("Alamat", household.alamat)
                    DetailFieldRow("Status Rumah", household.statusRumah)

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Anggota Keluarga (${members.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (canAddMember) {
                            TextButton(onClick = onAddMember) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                                Text("Tambah Anggota")
                            }
                        }
                    }

                    if (members.isEmpty()) {
                        Text(
                            text = "Belum ada anggota keluarga tercatat di KK ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        members.forEach { member ->
                            Card(
                                onClick = { onMemberClick(member) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.namaLengkap,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${member.statusDalamKeluarga} • ${member.jenisKelamin}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusTinggalBadge(member.statusTinggalEnum())
                                }
                            }
                        }
                    }
                }

                if (canDelete || canEdit) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (canDelete) {
                            OutlinedButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hapus")
                            }
                        }
                        if (canEdit) {
                            Button(
                                onClick = onEdit,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit KK")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResidentDetailDialog(
    resident: Resident,
    linkedHousehold: Household?,
    maskSensitive: Boolean,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCreateLetter: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 740.dp),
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
                            text = resident.namaLengkap,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            StatusTinggalBadge(resident.statusTinggalEnum())
                            if (resident.sampleData) SampleTagBadge()
                        }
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DetailFieldRow("NIK", formatSensitiveId(resident.nik, maskSensitive), isMono = true)
                    DetailFieldRow("Nomor KK", formatSensitiveId(resident.nomorKk, maskSensitive), isMono = true)
                    DetailFieldRow("No. Rumah", resident.nomorRumah.ifBlank { linkedHousehold?.nomorRumah.orEmpty() })
                    if (linkedHousehold != null) {
                        DetailFieldRow("Alamat", linkedHousehold.alamat)
                        DetailFieldRow("Status Rumah", linkedHousehold.statusRumah)
                    }
                    DetailFieldRow(
                        "Tempat / Tgl Lahir",
                        listOf(resident.tempatLahir, resident.tanggalLahir).filter { it.isNotBlank() }.joinToString(", ")
                    )
                    DetailFieldRow("Jenis Kelamin", resident.jenisKelamin)
                    DetailFieldRow("Agama", resident.agama)
                    DetailFieldRow("Status Perkawinan", resident.statusPerkawinan)
                    DetailFieldRow("Pekerjaan", resident.pekerjaan)
                    DetailFieldRow("Status dlm Keluarga", resident.statusDalamKeluarga)
                    DetailFieldRow("Status Tinggal", resident.statusTinggal)
                    if (resident.hasSpecialClassification() || resident.catatanKhusus.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "Klasifikasi Khusus & Bansos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (resident.hasSpecialClassification()) {
                            PriorityCategoryBadgesRow(
                                resident = resident,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                        if (resident.penerimaBansos) {
                            DetailFieldRow("Program Bansos", resident.jenisBansos.ifBlank { "Penerima Bantuan Sosial" })
                        }
                        if (resident.catatanKhusus.isNotBlank()) {
                            DetailFieldRow("Catatan Khusus", resident.catatanKhusus)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                if (onCreateLetter != null) {
                    OutlinedButton(
                        onClick = onCreateLetter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("resident_detail_create_letter_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat Surat Pengantar Otomatis")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (canDelete || canEdit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (canDelete) {
                            OutlinedButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hapus")
                            }
                        }
                        if (canEdit) {
                            Button(
                                onClick = onEdit,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Warga")
                            }
                        }
                    }
                }
            }
        }
    }
}
