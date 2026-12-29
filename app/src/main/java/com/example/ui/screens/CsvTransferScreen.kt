package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupRestoreMode
import com.example.data.backup.FirestoreBackupHelper
import com.example.data.backup.FirestoreBackupPackage
import com.example.data.csv.CsvHelper
import com.example.data.model.Household
import com.example.data.model.Resident
import com.example.ui.components.PrivacyNoticeBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvTransferScreen(
    households: List<Household>,
    residents: List<Resident>,
    announcementsCount: Int = 0,
    lettersCount: Int = 0,
    duesCount: Int = 0,
    cashTransactionsCount: Int = 0,
    sampleCount: Int,
    maskSensitive: Boolean,
    isBusy: Boolean,
    onToggleMask: () -> Unit,
    onImportCsvText: (String) -> Unit,
    onRequestBackupExport: (
        onReady: (suggestedFileName: String, jsonText: String, pkg: FirestoreBackupPackage) -> Unit
    ) -> Unit = { _ -> },
    onRestoreBackupPackage: (
        pkg: FirestoreBackupPackage,
        mode: BackupRestoreMode,
        onDone: () -> Unit
    ) -> Unit = { _, _, _ -> },
    onDeleteSampleData: () -> Unit,
    onLoadSampleData: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingCsvToWrite by remember { mutableStateOf<String?>(null) }
    var pendingBackupJsonToWrite by remember { mutableStateOf<String?>(null) }
    var pendingBackupDocCount by remember { mutableStateOf(0) }
    var pendingRestorePreview by remember { mutableStateOf<FirestoreBackupPackage?>(null) }
    var selectedRestoreMode by remember { mutableStateOf(BackupRestoreMode.MERGE_UPSERT) }

    var showPasteDialog by remember { mutableStateOf(false) }
    var pastedCsvText by remember { mutableStateOf("") }

    val exportBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val jsonContent = pendingBackupJsonToWrite
        val docCount = pendingBackupDocCount
        pendingBackupJsonToWrite = null
        pendingBackupDocCount = 0
        if (uri != null && jsonContent != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonContent.toByteArray(Charsets.UTF_8))
                }
                onNotify("File backup JSON Firestore ($docCount dokumen) berhasil disimpan.")
            } catch (e: Exception) {
                onNotify("Gagal menyimpan file backup JSON: ${e.localizedMessage}")
            }
        }
    }

    val importBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                if (jsonText.isNullOrBlank()) {
                    onNotify("File cadangan JSON yang dipilih kosong.")
                } else {
                    FirestoreBackupHelper.parseBackupPackage(jsonText)
                        .onSuccess { pkg ->
                            selectedRestoreMode = BackupRestoreMode.MERGE_UPSERT
                            pendingRestorePreview = pkg
                        }
                        .onFailure { err ->
                            onNotify(err.message ?: "File JSON cadangan tidak valid.")
                        }
                }
            } catch (e: Exception) {
                onNotify("Gagal membaca file backup JSON: ${e.localizedMessage}")
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingCsvToWrite
        pendingCsvToWrite = null
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                onNotify("File CSV berhasil disimpan.")
            } catch (e: Exception) {
                onNotify("Gagal menulis file CSV: ${e.localizedMessage}")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
                if (text.isNullOrBlank()) {
                    onNotify("File CSV yang dipilih kosong.")
                } else {
                    onImportCsvText(text)
                }
            } catch (e: Exception) {
                onNotify("Gagal membaca file CSV: ${e.localizedMessage}")
            }
        }
    }

    val totalLiveFirestoreDocs = households.size +
        residents.size +
        announcementsCount +
        lettersCount +
        duesCount +
        cashTransactionsCount

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PrivacyNoticeBanner(
                maskEnabled = maskSensitive,
                onToggleMask = onToggleMask
            )
        }

        // JSON Firestore Backup & Restore Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.testTag("firestore_backup_restore_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Backup & Restore Database (JSON)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cadangan penuh database Firestore ($totalLiveFirestoreDocs dokumen aktif)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "Simpan seluruh koleksi database Firestore (KK, Warga, Pengumuman, Surat QR, Iuran, Kas, dan Pengaturan RT) ke satu file JSON lokal, atau pulihkan kembali kapan saja.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackupCountPill("KK", households.size)
                        BackupCountPill("Warga", residents.size)
                        BackupCountPill("Info RT", announcementsCount)
                        BackupCountPill("Surat", lettersCount)
                        BackupCountPill("Iuran", duesCount)
                        BackupCountPill("Buku Kas", cashTransactionsCount)
                    }

                    Button(
                        onClick = {
                            onRequestBackupExport { suggestedName, jsonText, pkg ->
                                pendingBackupJsonToWrite = jsonText
                                pendingBackupDocCount = pkg.totalDocuments
                                exportBackupJsonLauncher.launch(suggestedName)
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("backup_firestore_json_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat Backup JSON Firestore")
                    }

                    FilledTonalButton(
                        onClick = {
                            importBackupJsonLauncher.launch(
                                arrayOf("application/json", "text/json", "text/plain", "*/*")
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("restore_firestore_json_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pulihkan Database dari File JSON")
                    }
                }
            }
        }

        // Export CSV Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ekspor Data ke CSV / Excel",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Format CSV dilengkapi UTF-8 BOM sehingga kolom NIK, Nomor KK, dan data kependudukan langsung terbaca rapi di Microsoft Excel maupun Google Sheets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            pendingCsvToWrite = CsvHelper.exportResidentsCsv(residents, households)
                            exportCsvLauncher.launch("data_warga_rt02_rw08.csv")
                        },
                        enabled = !isBusy && residents.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_warga_csv_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unduh Data Warga (${residents.size} data)")
                    }
                    FilledTonalButton(
                        onClick = {
                            pendingCsvToWrite = CsvHelper.exportHouseholdsCsv(households, residents)
                            exportCsvLauncher.launch("data_kk_rt02_rw08.csv")
                        },
                        enabled = !isBusy && households.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_kk_csv_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unduh Data KK (${households.size} KK)")
                    }
                }
            }
        }

        // Import CSV Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Impor Data Awal dari CSV / Spreadsheet",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Unggah file CSV berisikan kolom: nik, nama_lengkap, nomor_kk, nomor_rumah, alamat, status_rumah, tempat_lahir, tanggal_lahir, jenis_kelamin, agama, status_perkawinan, pekerjaan, status_dalam_keluarga, status_tinggal. KK yang belum ada akan dibuat otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                importCsvLauncher.launch(
                                    arrayOf("text/csv", "text/comma-separated-values", "application/csv", "text/plain", "*/*")
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("import_csv_file_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pilih File CSV")
                        }
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("paste_csv_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tempel CSV")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            pendingCsvToWrite = CsvHelper.generateImportTemplateCsv()
                            exportCsvLauncher.launch("template_impor_warga_rt02.csv")
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unduh Template CSV Impor")
                    }
                }
            }
        }

        // Sample Data Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Pengelolaan Data Contoh (Dummy Data)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (sampleCount > 0) {
                            "Terdapat $sampleCount data contoh aktif. Klik tombol di bawah untuk menghapus seluruh data contoh tanpa mengganggu data warga asli yang sudah Anda input."
                        } else {
                            "Data contoh telah dibersihkan. Anda dapat memuat kembali data contoh kapan saja jika diperlukan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (sampleCount > 0) {
                            OutlinedButton(
                                onClick = onDeleteSampleData,
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hapus Data Contoh ($sampleCount)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onLoadSampleData,
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Muat Data Contoh")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestorePreview?.let { previewPkg ->
        RestoreBackupConfirmDialog(
            pkg = previewPkg,
            selectedMode = selectedRestoreMode,
            isBusy = isBusy,
            onModeChange = { selectedRestoreMode = it },
            onConfirmRestore = {
                val targetPkg = previewPkg
                val targetMode = selectedRestoreMode
                pendingRestorePreview = null
                onRestoreBackupPackage(targetPkg, targetMode) {}
            },
            onDismiss = { pendingRestorePreview = null }
        )
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Tempel Teks CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tempel isi CSV (pemisah koma atau titik koma) termasuk baris header.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pastedCsvText,
                        onValueChange = { pastedCsvText = it },
                        placeholder = {
                            Text("nik,nama_lengkap,nomor_kk,nomor_rumah,alamat,status_rumah,tempat_lahir,tanggal_lahir,jenis_kelamin,agama,status_perkawinan,pekerjaan,status_dalam_keluarga,status_tinggal")
                        },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPasteDialog = false
                        onImportCsvText(pastedCsvText)
                        pastedCsvText = ""
                    },
                    enabled = pastedCsvText.isNotBlank()
                ) {
                    Text("Impor Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun BackupCountPill(label: String, count: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun RestoreBackupConfirmDialog(
    pkg: FirestoreBackupPackage,
    selectedMode: BackupRestoreMode,
    isBusy: Boolean,
    onModeChange: (BackupRestoreMode) -> Unit,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasAnyContent = pkg.totalDocuments > 0 || pkg.configCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Konfirmasi Restore Database",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = pkg.wilayahLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dibuat: ${FirestoreBackupHelper.formatReadableTimestamp(pkg.exportedAtMillis)} • v${pkg.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        RestoreSummaryLine("Kartu Keluarga (KK)", pkg.households.size)
                        RestoreSummaryLine("Data Warga", pkg.residents.size)
                        RestoreSummaryLine("Pengumuman & Agenda", pkg.announcements.size)
                        RestoreSummaryLine("Surat Pengantar QR", pkg.letters.size)
                        RestoreSummaryLine("Tagihan Iuran", pkg.dues.size)
                        RestoreSummaryLine("Transaksi Kas RT", pkg.cashTransactions.size)
                        RestoreSummaryLine("Pengaturan (Tarif & Kop Surat)", pkg.configCount)
                    }
                }

                Text(
                    text = "Pilih Mode Pemulihan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                BackupRestoreMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    val tag = if (mode == BackupRestoreMode.MERGE_UPSERT) {
                        "restore_mode_merge"
                    } else {
                        "restore_mode_replace"
                    }
                    Surface(
                        onClick = { onModeChange(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onModeChange(mode) }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 8.dp, start = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedMode == BackupRestoreMode.REPLACE_ALL) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Mode Ganti Penuh akan menghapus seluruh data Firestore saat ini sebelum menulis isi file cadangan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                enabled = !isBusy && hasAnyContent,
                colors = if (selectedMode == BackupRestoreMode.REPLACE_ALL) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("confirm_restore_json_button")
            ) {
                Text("Pulihkan (${pkg.totalDocuments} Dokumen)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun RestoreSummaryLine(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}
