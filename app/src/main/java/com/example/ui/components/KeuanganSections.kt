package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinancePeriodReport
import com.example.data.model.FinanceReportHelper
import com.example.data.model.KkArrearsSummary
import com.example.data.model.ReportPeriodType
import com.example.data.model.TreasurerVerifyStatus

enum class DuesFilterOption(val label: String) {
    SEMUA("Semua"),
    BELUM_LUNAS("Belum Lunas"),
    SEBAGIAN("Sebagian"),
    LUNAS("Lunas"),
    PERLU_VERIFIKASI("Perlu Verifikasi")
}

enum class CashFilterOption(val label: String) {
    SEMUA("Semua"),
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran"),
    MENUNGGU_ACC("Menunggu ACC RT")
}

@Composable
fun IuranWargaSection(
    dues: List<DuesRecord>,
    config: DuesConfig,
    selectedMonth: String,
    allMonthsMode: Boolean,
    arrearsList: List<KkArrearsSummary>,
    isBusy: Boolean,
    onStepMonth: (Int) -> Unit,
    onToggleAllMonths: (Boolean) -> Unit,
    onOpenConfigDialog: () -> Unit,
    onOpenGenerateDialog: () -> Unit,
    onPayDues: (DuesRecord) -> Unit,
    onVerifyDues: (DuesRecord, Boolean) -> Unit,
    onPrintReceiptPdf: (DuesRecord) -> Unit,
    onSendWhatsAppReminder: (DuesRecord) -> Unit,
    onSendKkArrearsReminder: (KkArrearsSummary) -> Unit,
    onViewTransferProof: (DuesRecord) -> Unit,
    onDeleteDues: (DuesRecord) -> Unit,
    onLoadSampleFinance: () -> Unit,
    canCreateBills: Boolean = true,
    canManageConfig: Boolean = true,
    canVerify: Boolean = true,
    canDelete: Boolean = true,
    canPayDues: Boolean = true
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterOption by remember { mutableStateOf(DuesFilterOption.SEMUA) }
    var showArrearsDrawer by remember { mutableStateOf(false) }

    val periodDues = remember(dues, selectedMonth, allMonthsMode) {
        if (allMonthsMode) dues else dues.filter { it.bulanTahun == selectedMonth }
    }
    val filteredDues = remember(periodDues, searchQuery, filterOption) {
        val q = searchQuery.trim().lowercase()
        periodDues.filter { item ->
            val matchQuery = q.isEmpty() ||
                item.kepalaKeluarga.lowercase().contains(q) ||
                item.nomorRumah.lowercase().contains(q) ||
                item.nomorKk.lowercase().contains(q) ||
                item.jenisIuran.lowercase().contains(q)
            val matchStatus = when (filterOption) {
                DuesFilterOption.SEMUA -> true
                DuesFilterOption.BELUM_LUNAS -> item.statusBayarEnum() == DuesPaymentStatus.BELUM_LUNAS
                DuesFilterOption.SEBAGIAN -> item.statusBayarEnum() == DuesPaymentStatus.SEBAGIAN
                DuesFilterOption.LUNAS -> item.statusBayarEnum() == DuesPaymentStatus.LUNAS
                DuesFilterOption.PERLU_VERIFIKASI -> item.verifikasiEnum() == TreasurerVerifyStatus.MENUNGGU
            }
            matchQuery && matchStatus
        }
    }

    val totalTagihan = remember(periodDues) { periodDues.sumOf { it.nominal } }
    val totalTerkumpul = remember(periodDues) { periodDues.sumOf { it.nominalDibayar.coerceAtMost(it.nominal) } }
    val totalTunggakanSemua = remember(arrearsList) { arrearsList.sumOf { it.totalArrearsNominal } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("iuran_warga_list"),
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
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Periode Tagihan Iuran",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (allMonthsMode) "Semua Bulan" else FinanceReportHelper.formatBulanLabel(selectedMonth),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!allMonthsMode) {
                                IconButton(onClick = { onStepMonth(-1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
                                }
                                IconButton(onClick = { onStepMonth(1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
                                }
                            }
                            FilterChip(
                                selected = allMonthsMode,
                                onClick = { onToggleAllMonths(!allMonthsMode) },
                                label = { Text("Semua") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniMetricBox(
                            label = "Terkumpul",
                            value = FinanceReportHelper.formatRupiah(totalTerkumpul),
                            sub = "dari ${FinanceReportHelper.formatRupiah(totalTagihan)}",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniMetricBox(
                            label = "Total Tunggakan",
                            value = FinanceReportHelper.formatRupiah(totalTunggakanSemua),
                            sub = "${arrearsList.size} KK menunggak",
                            accent = if (totalTunggakanSemua > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (canCreateBills || canManageConfig) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canCreateBills) {
                                Button(
                                    onClick = onOpenGenerateDialog,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("generate_monthly_dues_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Terbitkan Tagihan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (canManageConfig) {
                                OutlinedButton(
                                    onClick = onOpenConfigDialog,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_dues_config_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tarif & QRIS")
                                }
                            }
                        }
                    }

                    if (arrearsList.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showArrearsDrawer = !showArrearsDrawer },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("toggle_arrears_recap_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (showArrearsDrawer) {
                                    "Tutup Rekap Tunggakan (${arrearsList.size} KK)"
                                } else {
                                    "Lihat Rekap Tunggakan (${arrearsList.size} KK • ${FinanceReportHelper.formatRupiah(totalTunggakanSemua)})"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (showArrearsDrawer && arrearsList.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Rekap Tunggakan Iuran per Kepala Keluarga",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        arrearsList.forEach { arrears ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Rumah ${arrears.nomorRumah} • ${arrears.kepalaKeluarga}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${arrears.unpaidBillsCount} tagihan • ${arrears.monthsList.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tunggakan: ${FinanceReportHelper.formatRupiah(arrears.totalArrearsNominal)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSendKkArrearsReminder(arrears) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.NotificationsActive,
                                            contentDescription = "Kirim pengingat WhatsApp",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Cari KK, nomor rumah, atau jenis iuran...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DuesFilterOption.entries.forEach { opt ->
                    FilterChip(
                        selected = filterOption == opt,
                        onClick = { filterOption = opt },
                        label = { Text(opt.label) }
                    )
                }
            }
        }

        if (filteredDues.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Belum Ada Tagihan Iuran pada Filter Ini",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (canCreateBills) {
                                "Gunakan 'Terbitkan Tagihan' untuk membuat tagihan otomatis semua KK, atau muat contoh iuran."
                            } else {
                                "Belum ada tagihan iuran untuk periode atau filter yang dipilih."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (dues.isEmpty() && canCreateBills) {
                            OutlinedButton(
                                onClick = onLoadSampleFinance,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Muat Contoh Iuran & Kas")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredDues, key = { it.id }) { item ->
                DuesRecordCard(
                    item = item,
                    isBusy = isBusy,
                    canPay = canPayDues,
                    canVerify = canVerify,
                    canDelete = canDelete,
                    onPayClick = { onPayDues(item) },
                    onVerify = { approve -> onVerifyDues(item, approve) },
                    onPrintReceipt = { onPrintReceiptPdf(item) },
                    onWhatsAppReminder = { onSendWhatsAppReminder(item) },
                    onViewProof = { onViewTransferProof(item) },
                    onDelete = { onDeleteDues(item) }
                )
            }
        }
    }
}

@Composable
private fun DuesRecordCard(
    item: DuesRecord,
    isBusy: Boolean,
    canPay: Boolean = true,
    canVerify: Boolean = true,
    canDelete: Boolean = true,
    onPayClick: () -> Unit,
    onVerify: (Boolean) -> Unit,
    onPrintReceipt: () -> Unit,
    onWhatsAppReminder: () -> Unit,
    onViewProof: () -> Unit,
    onDelete: () -> Unit
) {
    val payStatus = item.statusBayarEnum()
    val verifyStatus = item.verifikasiEnum()
    val (statusBg, statusFg) = when (payStatus) {
        DuesPaymentStatus.LUNAS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        DuesPaymentStatus.SEBAGIAN -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        DuesPaymentStatus.BELUM_LUNAS -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    val (verBg, verFg) = when (verifyStatus) {
        TreasurerVerifyStatus.TERVERIFIKASI -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        TreasurerVerifyStatus.MENUNGGU -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        TreasurerVerifyStatus.DITOLAK -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        TreasurerVerifyStatus.BELUM -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.testTag("dues_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.kepalaKeluarga} • Rumah ${item.nomorRumah}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.jenisIuranEnum().label} • ${FinanceReportHelper.formatBulanLabel(item.bulanTahun)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = payStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Terbayar: ${FinanceReportHelper.formatRupiah(item.nominalDibayar)} / ${FinanceReportHelper.formatRupiah(item.nominal)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.sisaTagihan() > 0L) {
                    Text(
                        text = "Sisa ${FinanceReportHelper.formatRupiah(item.sisaTagihan())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { item.progressFraction() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (payStatus == DuesPaymentStatus.LUNAS) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = verBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = verifyStatus.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = verFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (item.metodeBayar.isNotBlank()) {
                    Text(
                        text = "${item.metodeBayar} • ${item.tanggalBayar}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.sisaTagihan() > 0L && canPay) {
                    Button(
                        onClick = onPayClick,
                        enabled = !isBusy,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (item.nominalDibayar > 0L) "Cicil / Lunasi" else "Bayar")
                    }
                }
                if (canVerify && item.nominalDibayar > 0L && verifyStatus != TreasurerVerifyStatus.TERVERIFIKASI) {
                    FilledTonalActionButton(
                        label = "Verifikasi Sah",
                        icon = Icons.Filled.VerifiedUser,
                        enabled = !isBusy,
                        onClick = { onVerify(true) }
                    )
                }
                if (item.nominalDibayar > 0L) {
                    OutlinedButton(
                        onClick = onPrintReceipt,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kuitansi PDF")
                    }
                }
                if (item.sisaTagihan() > 0L && canVerify) {
                    OutlinedButton(
                        onClick = onWhatsAppReminder,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ingatkan WA")
                    }
                }
                if (item.hasTransferProof()) {
                    OutlinedButton(
                        onClick = onViewProof,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bukti")
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus tagihan", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledTonalActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = Modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label)
    }
}

@Composable
fun BukuKasSection(
    transactions: List<CashTransaction>,
    isBusy: Boolean,
    onAddTransaction: () -> Unit,
    onEditTransaction: (CashTransaction) -> Unit,
    onApproveExpense: (CashTransaction, Boolean) -> Unit,
    onViewPhotoProof: (CashTransaction) -> Unit,
    onDeleteTransaction: (CashTransaction) -> Unit,
    onLoadSampleFinance: () -> Unit,
    canCreate: Boolean = true,
    canEdit: Boolean = true,
    canApprove: Boolean = true,
    canDelete: Boolean = true
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterOption by remember { mutableStateOf(CashFilterOption.SEMUA) }

    val totalIn = remember(transactions) {
        transactions.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }.sumOf { it.nominal }
    }
    val totalOutApproved = remember(transactions) {
        transactions.filter {
            it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
        }.sumOf { it.nominal }
    }
    val pendingExpenseCount = remember(transactions) {
        transactions.count {
            it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.MENUNGGU
        }
    }
    val saldoOtomatis = totalIn - totalOutApproved

    val filteredTx = remember(transactions, searchQuery, filterOption) {
        val q = searchQuery.trim().lowercase()
        transactions.filter { tx ->
            val matchQuery = q.isEmpty() ||
                tx.judul.lowercase().contains(q) ||
                tx.kategori.lowercase().contains(q) ||
                tx.picNama.lowercase().contains(q) ||
                tx.deskripsi.lowercase().contains(q)
            val matchFilter = when (filterOption) {
                CashFilterOption.SEMUA -> true
                CashFilterOption.PEMASUKAN -> tx.tipeEnum() == CashFlowType.PEMASUKAN
                CashFilterOption.PENGELUARAN -> tx.tipeEnum() == CashFlowType.PENGELUARAN
                CashFilterOption.MENUNGGU_ACC ->
                    tx.tipeEnum() == CashFlowType.PENGELUARAN && tx.persetujuanEnum() == ExpenseApprovalStatus.MENUNGGU
            }
            matchQuery && matchFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("buku_kas_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                                text = "Saldo Kas RT Otomatis",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FinanceReportHelper.formatRupiah(saldoOtomatis),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniMetricBox(
                            label = "Total Pemasukan",
                            value = FinanceReportHelper.formatRupiah(totalIn),
                            sub = "Kas masuk tercatat",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniMetricBox(
                            label = "Pengeluaran Sah",
                            value = FinanceReportHelper.formatRupiah(totalOutApproved),
                            sub = if (pendingExpenseCount > 0) "$pendingExpenseCount menunggu ACC RT" else "Semua disetujui",
                            accent = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (canCreate) {
                        Button(
                            onClick = onAddTransaction,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_cash_tx_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Catat Pemasukan / Pengeluaran")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Cari transaksi, kategori, atau petugas...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CashFilterOption.entries.forEach { opt ->
                    FilterChip(
                        selected = filterOption == opt,
                        onClick = { filterOption = opt },
                        label = {
                            Text(
                                if (opt == CashFilterOption.MENUNGGU_ACC && pendingExpenseCount > 0) {
                                    "${opt.label} ($pendingExpenseCount)"
                                } else opt.label
                            )
                        }
                    )
                }
            }
        }

        if (filteredTx.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Belum Ada Transaksi Kas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Catat pemasukan atau pengeluaran kas RT beserta foto bukti/nota.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (transactions.isEmpty() && canCreate) {
                            OutlinedButton(onClick = onLoadSampleFinance, modifier = Modifier.height(48.dp)) {
                                Text("Muat Contoh Kas & Iuran")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
                CashTransactionCard(
                    tx = tx,
                    isBusy = isBusy,
                    canEdit = canEdit,
                    canApprove = canApprove,
                    canDelete = canDelete,
                    onEdit = { onEditTransaction(tx) },
                    onApprove = { approve -> onApproveExpense(tx, approve) },
                    onViewProof = { onViewPhotoProof(tx) },
                    onDelete = { onDeleteTransaction(tx) }
                )
            }
        }
    }
}

@Composable
private fun CashTransactionCard(
    tx: CashTransaction,
    isBusy: Boolean,
    canEdit: Boolean = true,
    canApprove: Boolean = true,
    canDelete: Boolean = true,
    onEdit: () -> Unit,
    onApprove: (Boolean) -> Unit,
    onViewProof: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = tx.tipeEnum() == CashFlowType.PEMASUKAN
    val approval = tx.persetujuanEnum()
    val amountColor = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error

    Card(
        shape = RoundedCornerShape(18.dp),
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (isIncome) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = tx.kategoriEnum().label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncome) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (!isIncome) {
                            val (accBg, accFg) = when (approval) {
                                ExpenseApprovalStatus.DISETUJUI -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                ExpenseApprovalStatus.MENUNGGU -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                ExpenseApprovalStatus.DITOLAK -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                            }
                            Surface(color = accBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = approval.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tx.judul,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (tx.deskripsi.isNotBlank()) {
                        Text(
                            text = tx.deskripsi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "${if (isIncome) "+" else "-"}${FinanceReportHelper.formatRupiah(tx.nominal)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            Text(
                text = "${tx.tanggalTransaksi} • PIC: ${tx.picNama.ifBlank { "Pengurus RT" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canApprove && !isIncome && approval == ExpenseApprovalStatus.MENUNGGU) {
                    Button(
                        onClick = { onApprove(true) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setujui Ketua RT")
                    }
                    OutlinedButton(
                        onClick = { onApprove(false) },
                        enabled = !isBusy,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tolak")
                    }
                }
                if (tx.hasPhotoProof()) {
                    OutlinedButton(
                        onClick = onViewProof,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Foto Bukti")
                    }
                }
                if (canEdit) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit transaksi")
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus transaksi", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun LaporanKeuanganSection(
    report: FinancePeriodReport,
    periodType: ReportPeriodType,
    selectedDate: String,
    selectedMonth: String,
    selectedYear: String,
    onSelectPeriodType: (ReportPeriodType) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    onShareTransparency: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("laporan_keuangan_list"),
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
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Periode Laporan Keuangan Otomatis",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportPeriodType.entries.forEach { p ->
                            FilterChip(
                                selected = periodType == p,
                                onClick = { onSelectPeriodType(p) },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (periodType) {
                                ReportPeriodType.HARIAN -> "Tanggal: $selectedDate"
                                ReportPeriodType.BULANAN -> FinanceReportHelper.formatBulanLabel(selectedMonth)
                                ReportPeriodType.TAHUNAN -> "Tahun $selectedYear"
                                ReportPeriodType.SEMUA -> "Seluruh Riwayat Kas RT"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (periodType != ReportPeriodType.SEMUA) {
                            Row {
                                IconButton(onClick = { onStepPeriod(-1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Periode sebelumnya")
                                }
                                IconButton(onClick = { onStepPeriod(1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Periode berikutnya")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Neraca & Saldo Kas
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rekapitulasi Neraca Kas (${report.periodLabel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    NeracaRow("Saldo Awal Periode", FinanceReportHelper.formatRupiah(report.saldoAwalPeriode))
                    NeracaRow("Total Pemasukan (+)", FinanceReportHelper.formatRupiah(report.totalPemasukan), MaterialTheme.colorScheme.secondary)
                    NeracaRow("Pengeluaran Disetujui (-)", FinanceReportHelper.formatRupiah(report.totalPengeluaranDisetujui), MaterialTheme.colorScheme.error)
                    if (report.totalPengeluaranMenunggu > 0L) {
                        NeracaRow("Menunggu ACC Ketua RT", FinanceReportHelper.formatRupiah(report.totalPengeluaranMenunggu), MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NeracaRow(
                        "Saldo Akhir Kas RT",
                        FinanceReportHelper.formatRupiah(report.saldoAkhirPeriode),
                        MaterialTheme.colorScheme.tertiary,
                        bold = true
                    )
                }
            }
        }

        // Grouped Bar Chart
        item {
            CashFlowBarChartCard(
                chartPoints = report.chartPoints,
                periodLabel = report.periodLabel
            )
        }

        // Ekspor PDF, Excel & Bagikan Transparansi Warga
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
                    Text(
                        text = "Ekspor & Transparansi Keuangan Warga",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_finance_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Laporan PDF")
                        }
                        OutlinedButton(
                            onClick = onExportExcel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_finance_excel_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekspor Excel")
                        }
                    }
                    Button(
                        onClick = onShareTransparency,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_finance_transparency_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bagikan Laporan Transparansi ke Warga")
                    }
                }
            }
        }

        // Category Breakdowns
        if (report.incomeByCategory.isNotEmpty() || report.expenseByCategory.isNotEmpty()) {
            item {
                CategoryBreakdownCard(
                    title = "Rincian per Kategori",
                    income = report.incomeByCategory,
                    expense = report.expenseByCategory
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    title: String,
    income: List<CategoryBreakdownItem>,
    expense: List<CategoryBreakdownItem>
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (income.isNotEmpty()) {
                Text("Pemasukan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                income.forEach {
                    NeracaRow("${it.category} (${it.count}x)", FinanceReportHelper.formatRupiah(it.total), MaterialTheme.colorScheme.secondary)
                }
            }
            if (expense.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Pengeluaran Disetujui", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                expense.forEach {
                    NeracaRow("${it.category} (${it.count}x)", FinanceReportHelper.formatRupiah(it.total), MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun NeracaRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun MiniMetricBox(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
