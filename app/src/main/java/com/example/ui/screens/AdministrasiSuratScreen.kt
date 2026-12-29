package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CoverLetter
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.data.model.Resident
import com.example.data.model.UiState
import com.example.ui.components.EmptyDataState
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.formatSensitiveId
import com.example.ui.components.letterTypeIcon
import com.example.ui.components.shareCoverLetterText
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.FilterState

internal fun filterLettersList(
    letters: List<CoverLetter>,
    query: String,
    letterType: LetterType?,
    approvalStatus: LetterApprovalStatus? = null,
    onlineOnly: Boolean = false
): List<CoverLetter> {
    val q = query.trim().lowercase()
    return letters.filter { letter ->
        val matchesType = letterType == null || letter.letterTypeEnum() == letterType
        val matchesApproval = approvalStatus == null || letter.approvalStatusEnum() == approvalStatus
        val matchesOnline = !onlineOnly || letter.submissionModeEnum() == LetterSubmissionMode.ONLINE_WARGA
        val matchesQuery = q.isEmpty() ||
            letter.namaWarga.lowercase().contains(q) ||
            letter.nik.lowercase().contains(q) ||
            letter.nomorSurat.lowercase().contains(q) ||
            letter.signatureCode.lowercase().contains(q) ||
            letter.keperluan.lowercase().contains(q) ||
            letter.letterTypeEnum().label.lowercase().contains(q)
        matchesType && matchesApproval && matchesOnline && matchesQuery
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdministrasiSuratScreen(
    lettersState: UiState<List<CoverLetter>>,
    letterConfig: LetterTemplateConfig,
    residents: List<Resident>,
    filter: FilterState,
    maskSensitive: Boolean,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onSearchChange: (String) -> Unit,
    onLetterTypeToggle: (LetterType?) -> Unit,
    onApprovalFilterToggle: (LetterApprovalStatus?) -> Unit,
    onToggleOnlineOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onCreateLetter: (LetterSubmissionMode) -> Unit,
    onEditLetter: (CoverLetter) -> Unit,
    onPreviewQrLetter: (CoverLetter) -> Unit,
    onOpenApprovalDialog: (CoverLetter) -> Unit,
    onViewAttachment: (CoverLetter) -> Unit,
    onToggleDigitalSign: (CoverLetter, Boolean) -> Unit,
    onDeleteLetter: (CoverLetter) -> Unit,
    onOpenTemplateConfig: () -> Unit,
    onOpenVerifier: (List<CoverLetter>) -> Unit,
    onLoadSampleLetters: () -> Unit,
    onNotify: (String) -> Unit,
    canCreatePengurusLetter: Boolean = true,
    canSubmitOnline: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    canApprove: Boolean = true,
    canManageTemplates: Boolean = true
) {
    val context = LocalContext.current

    when (lettersState) {
        is UiState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(modifier = Modifier.testTag("surat_loading_indicator"))
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Memuat riwayat surat & template administrasi...",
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
                    text = "Gagal Memuat Arsip Persuratan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lettersState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("surat_retry_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Muat Ulang")
                }
            }
        }
        is UiState.Success -> {
            val letters = lettersState.data
            val filtered = remember(
                letters,
                filter.searchQuery,
                filter.letterType,
                filter.letterApprovalStatus,
                filter.letterOnlineOnly
            ) {
                filterLettersList(
                    letters = letters,
                    query = filter.searchQuery,
                    letterType = filter.letterType,
                    approvalStatus = filter.letterApprovalStatus,
                    onlineOnly = filter.letterOnlineOnly
                )
            }
            val pendingCount = remember(letters) {
                letters.count { it.approvalStatusEnum() == LetterApprovalStatus.MENUNGGU }
            }
            val signedCount = remember(letters) {
                letters.count { it.signedDigital && it.approvalStatusEnum() == LetterApprovalStatus.DISETUJUI }
            }
            val onlineCount = remember(letters) {
                letters.count { it.submissionModeEnum() == LetterSubmissionMode.ONLINE_WARGA }
            }
            val typeCounts = remember(letters) {
                LetterType.entries.associateWith { type ->
                    letters.count { it.letterTypeEnum() == type }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("surat_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header & Primary Actions Card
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
                                            imageVector = Icons.Filled.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Administrasi Surat Menyurat",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "11 Template • Pengajuan Online • ACC Ketua RT • PDF, Cetak & QR (${letterConfig.rtLabel} ${letterConfig.rwLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LetterStatPill(
                                    label = "Riwayat",
                                    count = letters.size,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                LetterStatPill(
                                    label = "Tunggu ACC",
                                    count = pendingCount,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.weight(1f)
                                )
                                LetterStatPill(
                                    label = "Sah QR",
                                    count = signedCount,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                LetterStatPill(
                                    label = "Online",
                                    count = onlineCount,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canCreatePengurusLetter) {
                                    Button(
                                        onClick = { onCreateLetter(LetterSubmissionMode.PENGURUS) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("add_letter_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Buat Surat", maxLines = 1)
                                    }
                                }
                                if (canSubmitOnline) {
                                    Button(
                                        onClick = { onCreateLetter(LetterSubmissionMode.ONLINE_WARGA) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("online_request_letter_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Ajukan Online", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canManageTemplates) {
                                    OutlinedButton(
                                        onClick = onOpenTemplateConfig,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_template_config_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Template & Kop", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenVerifier(letters) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("verify_qr_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Cek Kode QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Kepatuhan Kewenangan: Surat bersifat pengantar/keterangan tingkat ${letterConfig.rtLabel} (${letterConfig.kelurahan}) dan dapat disesuaikan di menu Template & Kop.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                // Filter 11 Templates
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Filter 11 Template Surat (${residents.size} data warga siap tarik)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = filter.letterType == null,
                                onClick = { onLetterTypeToggle(null) },
                                label = { Text("Semua (${letters.size})") },
                                modifier = Modifier.testTag("chip_surat_semua")
                            )
                            LetterType.entries.forEach { type ->
                                val count = typeCounts[type] ?: 0
                                FilterChip(
                                    selected = filter.letterType == type,
                                    onClick = { onLetterTypeToggle(type) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = letterTypeIcon(type),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("${type.shortLabel} ($count)") },
                                    modifier = Modifier.testTag("chip_surat_${type.name.lowercase()}")
                                )
                            }
                        }

                        // Approval & Online filter row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = filter.letterOnlineOnly,
                                onClick = onToggleOnlineOnly,
                                label = { Text("Online Warga ($onlineCount)") },
                                modifier = Modifier.testTag("chip_surat_online")
                            )
                            LetterApprovalStatus.entries.forEach { status ->
                                val count = letters.count { it.approvalStatusEnum() == status }
                                FilterChip(
                                    selected = filter.letterApprovalStatus == status,
                                    onClick = { onApprovalFilterToggle(status) },
                                    label = { Text("${status.shortLabel} ($count)") },
                                    modifier = Modifier.testTag("chip_approval_${status.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Search bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = filter.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("letter_search_field"),
                            label = { Text("Cari Nama Warga, NIK, Nomor Surat, atau Kode QR") },
                            placeholder = { Text("Misal: Hendra, 001/${letterConfig.kodeSuratWilayah}, Usaha, RT02-...") },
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

                        val hasActiveFilter = filter.searchQuery.isNotBlank() ||
                            filter.letterType != null ||
                            filter.letterApprovalStatus != null ||
                            filter.letterOnlineOnly
                        if (hasActiveFilter) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Menampilkan ${filtered.size} dari ${letters.size} surat",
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

                if (letters.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EmptyDataState(
                                icon = Icons.Filled.Description,
                                title = "Belum Ada Riwayat Surat",
                                description = "Buat atau ajukan surat pengantar dari 11 template resmi tingkat RT serta pantau status pengesahannya.",
                                actionLabel = when {
                                    canCreatePengurusLetter -> "Buat Surat Pertama"
                                    canSubmitOnline -> "Ajukan Surat Online"
                                    else -> null
                                },
                                onAction = when {
                                    canCreatePengurusLetter -> ({ onCreateLetter(LetterSubmissionMode.PENGURUS) })
                                    canSubmitOnline -> ({ onCreateLetter(LetterSubmissionMode.ONLINE_WARGA) })
                                    else -> null
                                }
                            )
                            if (canCreatePengurusLetter) {
                                OutlinedButton(
                                    onClick = onLoadSampleLetters,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("load_sample_letters_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Muat Contoh Surat & Pengajuan Online")
                                }
                            }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        EmptyDataState(
                            icon = Icons.Filled.Search,
                            title = "Tidak Ada Surat yang Cocok",
                            description = "Coba ubah kata kunci pencarian atau filter status/jenis surat.",
                            actionLabel = "Reset Filter",
                            onAction = onClearFilters
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { letter ->
                        CoverLetterCard(
                            letter = letter,
                            letterConfig = letterConfig,
                            maskSensitive = maskSensitive,
                            canApprove = canApprove,
                            canEdit = canEdit,
                            canDelete = canDelete,
                            onPreviewQr = { onPreviewQrLetter(letter) },
                            onApproveClick = { onOpenApprovalDialog(letter) },
                            onViewAttachment = { onViewAttachment(letter) },
                            onToggleSign = { onToggleDigitalSign(letter, !letter.signedDigital) },
                            onShare = { shareCoverLetterText(context, letter, letterConfig, onNotify) },
                            onEdit = { onEditLetter(letter) },
                            onDelete = { onDeleteLetter(letter) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterStatPill(
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverLetterCard(
    letter: CoverLetter,
    letterConfig: LetterTemplateConfig,
    maskSensitive: Boolean,
    canApprove: Boolean = true,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onPreviewQr: () -> Unit,
    onApproveClick: () -> Unit,
    onViewAttachment: () -> Unit,
    onToggleSign: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val type = letter.letterTypeEnum()
    val approval = letter.approvalStatusEnum()
    val submission = letter.submissionModeEnum()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("letter_card_${letter.id}"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (letter.signedDigital && approval == LetterApprovalStatus.DISETUJUI) 1.25.dp else 1.dp,
            color = when {
                approval == LetterApprovalStatus.DITOLAK -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                letter.signedDigital && approval == LetterApprovalStatus.DISETUJUI ->
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                approval == LetterApprovalStatus.MENUNGGU ->
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = letterTypeIcon(type),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Status Persetujuan Ketua RT
                val (approvalBg, approvalFg, approvalIcon) = when (approval) {
                    LetterApprovalStatus.DISETUJUI -> Triple(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                        if (letter.signedDigital) Icons.Filled.Verified else Icons.Filled.CheckCircle
                    )
                    LetterApprovalStatus.MENUNGGU -> Triple(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer,
                        Icons.Filled.Pending
                    )
                    LetterApprovalStatus.DITOLAK -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                        Icons.Filled.Block
                    )
                }
                Surface(color = approvalBg, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(approvalIcon, contentDescription = null, tint = approvalFg, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (approval == LetterApprovalStatus.DISETUJUI && letter.signedDigital) {
                                "Disetujui & QR Sah"
                            } else {
                                approval.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = approvalFg
                        )
                    }
                }

                if (submission == LetterSubmissionMode.ONLINE_WARGA) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Online Warga",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (letter.hasAttachment()) {
                    Surface(
                        onClick = onViewAttachment,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Dokumen Syarat",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (letter.sampleData) {
                    SampleTagBadge()
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = letter.namaWarga,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "No. Surat: ${letter.nomorSurat} • ${letter.tanggalSurat}",
                    style = MonoNumberStyle,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "NIK: ${formatSensitiveId(letter.nik, maskSensitive)} • ${letter.alamat}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = letter.keperluan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Kewenangan: ${letter.signerAuthorityEnum().label} (${letter.penandatanganNama})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (letter.catatanKetuaRt.isNotBlank()) {
                        Text(
                            text = "Catatan Ketua RT: ${letter.catatanKetuaRt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (approval == LetterApprovalStatus.DITOLAK) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                    }
                    if (letter.signedDigital && letter.signatureCode.isNotBlank()) {
                        Text(
                            text = "Kode QR: ${letter.signatureCode} • ${letterConfig.rtLabel}",
                            style = MonoNumberStyle,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledButtonSmall(
                        label = "Pratinjau & Cetak",
                        icon = Icons.Filled.QrCode2,
                        onClick = onPreviewQr,
                        modifier = Modifier.testTag("preview_letter_${letter.id}")
                    )
                    if (canApprove) {
                        if (approval == LetterApprovalStatus.MENUNGGU) {
                            Button(
                                onClick = onApproveClick,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("approve_letter_${letter.id}")
                            ) {
                                Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ACC Ketua RT", maxLines = 1)
                            }
                        } else if (approval == LetterApprovalStatus.DISETUJUI) {
                            TextButton(
                                onClick = onToggleSign,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sign_letter_${letter.id}")
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (letter.signedDigital) "Lepas QR" else "Sahkan QR")
                            }
                        }
                    }
                }

                Row {
                    if (letter.hasAttachment()) {
                        IconButton(
                            onClick = onViewAttachment,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("attachment_letter_${letter.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = "Lihat persyaratan ${letter.nomorSurat}",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("share_letter_${letter.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Bagikan surat ${letter.nomorSurat}",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (canEdit) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_letter_${letter.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit surat ${letter.nomorSurat}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_letter_${letter.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Hapus surat ${letter.nomorSurat}",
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
private fun FilledButtonSmall(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, maxLines = 1)
    }
}
