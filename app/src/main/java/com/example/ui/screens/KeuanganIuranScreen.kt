package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.finance.FinanceMediaAndExportHelper
import com.example.data.model.CashTransaction
import com.example.data.model.DuesConfig
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.FinanceReportHelper
import com.example.data.model.Household
import com.example.data.model.ReportPeriodType
import com.example.data.model.UiState
import com.example.ui.components.BukuKasSection
import com.example.ui.components.CashTransactionFormDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.DuesBillCreateDialog
import com.example.ui.components.DuesConfigDialog
import com.example.ui.components.DuesPaymentDialog
import com.example.ui.components.IuranWargaSection
import com.example.ui.components.LaporanKeuanganSection
import com.example.ui.components.PhotoProofViewerDialog
import com.example.ui.viewmodel.KeuanganSubTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeuanganIuranScreen(
    duesState: UiState<List<DuesRecord>>,
    cashTransactionsState: UiState<List<CashTransaction>>,
    duesConfig: DuesConfig,
    households: List<Household>,
    activeSubTab: KeuanganSubTab,
    isBusy: Boolean,
    onSelectSubTab: (KeuanganSubTab) -> Unit,
    onRetry: () -> Unit,
    onSaveDuesConfig: (DuesConfig, () -> Unit) -> Unit,
    onGenerateMonthlyDues: (String, DuesType, Long, () -> Unit) -> Unit,
    onSaveDuesRecord: (DuesRecord, () -> Unit) -> Unit,
    onRecordDuesPayment: (
        dues: DuesRecord,
        deltaNominal: Long,
        metodeBayar: String,
        tanggalBayar: String,
        buktiNama: String,
        buktiBase64: String,
        verifiedImmediately: Boolean,
        catatKeBukuKas: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onVerifyDuesPayment: (DuesRecord, Boolean) -> Unit,
    onDeleteDuesRecord: (String, () -> Unit) -> Unit,
    onSaveCashTransaction: (CashTransaction, () -> Unit) -> Unit,
    onApproveCashTransaction: (CashTransaction, Boolean) -> Unit,
    onDeleteCashTransaction: (String, () -> Unit) -> Unit,
    onLoadSampleFinance: () -> Unit,
    onNotify: (String) -> Unit,
    openCashTxRequestNonce: Int = 0,
    canCreateOrEdit: Boolean = true,
    canDelete: Boolean = true,
    canApproveOrVerify: Boolean = true,
    canManageConfig: Boolean = true,
    canPayDues: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMonth by remember { mutableStateOf(FinanceReportHelper.currentBulanTahun()) }
    var allMonthsMode by remember { mutableStateOf(false) }
    var reportPeriodType by remember { mutableStateOf(ReportPeriodType.BULANAN) }
    var selectedDate by remember { mutableStateOf(FinanceReportHelper.currentTanggalDdMmYyyy()) }
    var selectedYear by remember { mutableStateOf(FinanceReportHelper.currentYear()) }

    var showConfigDialog by remember { mutableStateOf(false) }
    var showGenerateDuesDialog by remember { mutableStateOf(false) }
    var payingDues by remember { mutableStateOf<DuesRecord?>(null) }
    var deletingDues by remember { mutableStateOf<DuesRecord?>(null) }

    var showCashTxDialog by remember { mutableStateOf(false) }
    var editingCashTx by remember { mutableStateOf<CashTransaction?>(null) }
    var deletingCashTx by remember { mutableStateOf<CashTransaction?>(null) }

    LaunchedEffect(openCashTxRequestNonce) {
        if (openCashTxRequestNonce > 0) {
            editingCashTx = null
            showCashTxDialog = true
        }
    }

    var viewingProof by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingReceiptDues by remember { mutableStateOf<DuesRecord?>(null) }

    val duesList = (duesState as? UiState.Success)?.data ?: emptyList()
    val txList = (cashTransactionsState as? UiState.Success)?.data ?: emptyList()

    val report = remember(txList, duesList, reportPeriodType, selectedDate, selectedMonth, selectedYear) {
        FinanceReportHelper.buildPeriodReport(
            allTransactions = txList,
            allDues = duesList,
            periodType = reportPeriodType,
            selectedDate = selectedDate,
            selectedBulanTahun = selectedMonth,
            selectedYear = selectedYear
        )
    }

    val pdfReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val periodTx = FinanceReportHelper.filterTransactionsByPeriod(
                    transactions = txList,
                    periodType = reportPeriodType,
                    selectedDate = selectedDate,
                    selectedBulanTahun = selectedMonth,
                    selectedYear = selectedYear
                )
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            FinanceMediaAndExportHelper.writeFinancialReportPdf(
                                outputStream = out,
                                report = report,
                                transactions = periodTx,
                                dues = duesList.filter { allMonthsMode || it.bulanTahun == selectedMonth },
                                config = duesConfig
                            )
                        } ?: error("Gagal membuka berkas tujuan PDF.")
                    }
                }
                res.onSuccess {
                    onNotify("Laporan Keuangan PDF berhasil diekspor.")
                }.onFailure { err ->
                    onNotify("Gagal mengekspor PDF: ${err.localizedMessage}")
                }
            }
        }
    }

    val excelReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.ms-excel")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val periodTx = FinanceReportHelper.filterTransactionsByPeriod(
                    transactions = txList,
                    periodType = reportPeriodType,
                    selectedDate = selectedDate,
                    selectedBulanTahun = selectedMonth,
                    selectedYear = selectedYear
                )
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            FinanceMediaAndExportHelper.writeFinancialExcelXml(
                                outputStream = out,
                                report = report,
                                transactions = periodTx,
                                dues = duesList
                            )
                        } ?: error("Gagal membuka berkas tujuan Excel.")
                    }
                }
                res.onSuccess {
                    onNotify("Laporan Keuangan Excel (.xls) berhasil disimpan.")
                }.onFailure { err ->
                    onNotify("Gagal mengekspor Excel: ${err.localizedMessage}")
                }
            }
        }
    }

    val receiptPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val targetDues = pendingReceiptDues
        pendingReceiptDues = null
        if (uri != null && targetDues != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            FinanceMediaAndExportHelper.writeDuesReceiptPdf(out, targetDues, duesConfig)
                        } ?: error("Gagal membuka file kuitansi PDF.")
                    }
                }
                res.onSuccess {
                    onNotify("Kuitansi PDF ${targetDues.kepalaKeluarga} berhasil dicetak/disimpan.")
                }.onFailure { err ->
                    onNotify("Gagal mencetak kuitansi: ${err.localizedMessage}")
                }
            }
        }
    }

    fun launchWhatsAppOrShare(text: String, chooserTitle: String) {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
        val launchedWa = runCatching { context.startActivity(waIntent) }.isSuccess
        if (!launchedWa) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            }.onFailure {
                onNotify("Tidak ditemukan aplikasi berbagi / WhatsApp di perangkat.")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = KeuanganSubTab.entries.indexOf(activeSubTab),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            KeuanganSubTab.entries.forEach { tab ->
                val selected = activeSubTab == tab
                Tab(
                    selected = selected,
                    onClick = { onSelectSubTab(tab) },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when (tab) {
                                    KeuanganSubTab.IURAN -> Icons.Filled.Payments
                                    KeuanganSubTab.BUKU_KAS -> Icons.Filled.AccountBalanceWallet
                                    KeuanganSubTab.LAPORAN -> Icons.Filled.BarChart
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    modifier = Modifier.testTag("keuangan_subtab_${tab.name.lowercase()}")
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when {
            duesState is UiState.Loading || cashTransactionsState is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Memuat data Keuangan & Iuran RT...")
                    }
                }
            }
            duesState is UiState.Error || cashTransactionsState is UiState.Error -> {
                val msg = (duesState as? UiState.Error)?.message
                    ?: (cashTransactionsState as? UiState.Error)?.message
                    ?: "Gagal memuat modul keuangan."
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = onRetry, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Muat Ulang")
                    }
                }
            }
            else -> {
                when (activeSubTab) {
                    KeuanganSubTab.IURAN -> IuranWargaSection(
                        dues = duesList,
                        config = duesConfig,
                        selectedMonth = selectedMonth,
                        allMonthsMode = allMonthsMode,
                        arrearsList = report.arrearsByKk,
                        isBusy = isBusy,
                        onStepMonth = { delta -> selectedMonth = stepMonthString(selectedMonth, delta) },
                        onToggleAllMonths = { allMonthsMode = it },
                        onOpenConfigDialog = { showConfigDialog = true },
                        onOpenGenerateDialog = { showGenerateDuesDialog = true },
                        onPayDues = { payingDues = it },
                        onVerifyDues = { item, approve -> onVerifyDuesPayment(item, approve) },
                        onPrintReceiptPdf = { item ->
                            pendingReceiptDues = item
                            val safeName = item.kepalaKeluarga.replace(Regex("[^A-Za-z0-9]"), "_").take(20)
                            receiptPdfLauncher.launch("Kuitansi_${safeName}_${item.bulanTahun}.pdf")
                        },
                        onSendWhatsAppReminder = { item ->
                            launchWhatsAppOrShare(
                                text = item.toWhatsAppReminderText(duesConfig),
                                chooserTitle = "Kirim Pengingat Iuran via WhatsApp"
                            )
                        },
                        onSendKkArrearsReminder = { arrears ->
                            val text = buildString {
                                appendLine("Assalamu'alaikum / Selamat sejahtera Bpk/Ibu *${arrears.kepalaKeluarga}* (Rumah ${arrears.nomorRumah}),")
                                appendLine()
                                appendLine("Rekap tunggakan iuran warga RT 02 RW 08:")
                                arrears.monthsList.forEach { appendLine("• $it") }
                                appendLine("Total Tunggakan: *${FinanceReportHelper.formatRupiah(arrears.totalArrearsNominal)}*")
                                appendLine()
                                if (duesConfig.namaBankRekening.isNotBlank()) {
                                    appendLine("Transfer ke: ${duesConfig.namaBankRekening}")
                                }
                                append("Terima kasih atas kerja samanya.")
                            }
                            launchWhatsAppOrShare(text, "Kirim Rekap Tunggakan ke WhatsApp")
                        },
                        onViewTransferProof = { item ->
                            viewingProof = Triple(
                                "Bukti Transfer • ${item.kepalaKeluarga}",
                                item.buktiTransferNama,
                                item.buktiTransferBase64
                            )
                        },
                        onDeleteDues = { deletingDues = it },
                        onLoadSampleFinance = onLoadSampleFinance,
                        canCreateBills = canCreateOrEdit,
                        canManageConfig = canManageConfig,
                        canVerify = canApproveOrVerify,
                        canDelete = canDelete,
                        canPayDues = canPayDues
                    )

                    KeuanganSubTab.BUKU_KAS -> BukuKasSection(
                        transactions = txList,
                        isBusy = isBusy,
                        onAddTransaction = {
                            editingCashTx = null
                            showCashTxDialog = true
                        },
                        onEditTransaction = { tx ->
                            editingCashTx = tx
                            showCashTxDialog = true
                        },
                        onApproveExpense = { tx, approve -> onApproveCashTransaction(tx, approve) },
                        onViewPhotoProof = { tx ->
                            viewingProof = Triple(
                                "Bukti Transaksi • ${tx.judul}",
                                tx.buktiFotoNama,
                                tx.buktiFotoBase64
                            )
                        },
                        onDeleteTransaction = { deletingCashTx = it },
                        onLoadSampleFinance = onLoadSampleFinance,
                        canCreate = canCreateOrEdit,
                        canEdit = canCreateOrEdit,
                        canApprove = canApproveOrVerify,
                        canDelete = canDelete
                    )

                    KeuanganSubTab.LAPORAN -> LaporanKeuanganSection(
                        report = report,
                        periodType = reportPeriodType,
                        selectedDate = selectedDate,
                        selectedMonth = selectedMonth,
                        selectedYear = selectedYear,
                        onSelectPeriodType = { reportPeriodType = it },
                        onStepPeriod = { delta ->
                            when (reportPeriodType) {
                                ReportPeriodType.HARIAN -> selectedDate = stepDayString(selectedDate, delta)
                                ReportPeriodType.BULANAN -> selectedMonth = stepMonthString(selectedMonth, delta)
                                ReportPeriodType.TAHUNAN -> {
                                    val yr = (selectedYear.toIntOrNull() ?: 2026) + delta
                                    selectedYear = yr.coerceIn(2020, 2100).toString()
                                }
                                ReportPeriodType.SEMUA -> Unit
                            }
                        },
                        onExportPdf = {
                            val suffix = when (reportPeriodType) {
                                ReportPeriodType.HARIAN -> selectedDate
                                ReportPeriodType.BULANAN -> selectedMonth
                                ReportPeriodType.TAHUNAN -> selectedYear
                                ReportPeriodType.SEMUA -> "Semua"
                            }
                            pdfReportLauncher.launch("Laporan_Keuangan_RT02_$suffix.pdf")
                        },
                        onExportExcel = {
                            val suffix = when (reportPeriodType) {
                                ReportPeriodType.HARIAN -> selectedDate
                                ReportPeriodType.BULANAN -> selectedMonth
                                ReportPeriodType.TAHUNAN -> selectedYear
                                ReportPeriodType.SEMUA -> "Semua"
                            }
                            excelReportLauncher.launch("Laporan_Keuangan_RT02_$suffix.xls")
                        },
                        onShareTransparency = {
                            val shareText = report.toShareableTransparencyText(duesConfig)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan RT 02 RW 08 (${report.periodLabel})")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Bagikan Transparansi Keuangan ke Warga"))
                            }.onFailure {
                                onNotify("Tidak ditemukan aplikasi berbagi teks.")
                            }
                        }
                    )
                }
            }
        }
    }

    if (showConfigDialog) {
        DuesConfigDialog(
            initial = duesConfig,
            isBusy = isBusy,
            onSave = { updated ->
                onSaveDuesConfig(updated) { showConfigDialog = false }
            },
            onDismiss = { showConfigDialog = false }
        )
    }

    if (showGenerateDuesDialog) {
        DuesBillCreateDialog(
            households = households,
            config = duesConfig,
            defaultMonth = selectedMonth,
            isBusy = isBusy,
            onGenerateAllKk = { bulanTahun, jenis, nominal ->
                onGenerateMonthlyDues(bulanTahun, jenis, nominal) {
                    selectedMonth = bulanTahun
                    allMonthsMode = false
                    showGenerateDuesDialog = false
                }
            },
            onCreateSingleKk = { record ->
                onSaveDuesRecord(record) {
                    selectedMonth = record.bulanTahun
                    allMonthsMode = false
                    showGenerateDuesDialog = false
                }
            },
            onDismiss = { showGenerateDuesDialog = false }
        )
    }

    payingDues?.let { item ->
        DuesPaymentDialog(
            dues = item,
            config = duesConfig,
            isBusy = isBusy,
            onSubmitPayment = { delta, metode, tanggal, nama, base64, verifyNow, catatKas ->
                onRecordDuesPayment(item, delta, metode, tanggal, nama, base64, verifyNow, catatKas) {
                    payingDues = null
                }
            },
            onDismiss = { payingDues = null },
            onNotify = onNotify,
            canDirectVerify = canApproveOrVerify
        )
    }

    if (showCashTxDialog) {
        CashTransactionFormDialog(
            initial = editingCashTx,
            config = duesConfig,
            households = households,
            isBusy = isBusy,
            onSave = { tx ->
                onSaveCashTransaction(tx) {
                    showCashTxDialog = false
                    editingCashTx = null
                }
            },
            onDismiss = {
                showCashTxDialog = false
                editingCashTx = null
            },
            onNotify = onNotify
        )
    }

    viewingProof?.let { (title, fileName, base64) ->
        PhotoProofViewerDialog(
            title = title,
            fileName = fileName,
            base64 = base64,
            onDismiss = { viewingProof = null }
        )
    }

    deletingDues?.let { item ->
        DeleteConfirmDialog(
            title = "Hapus Tagihan Iuran",
            message = "Yakin ingin menghapus tagihan ${item.jenisIuran} atas nama ${item.kepalaKeluarga} (${item.bulanTahun})?",
            onConfirm = {
                val id = item.id
                deletingDues = null
                onDeleteDuesRecord(id) {}
            },
            onDismiss = { deletingDues = null }
        )
    }

    deletingCashTx?.let { tx ->
        DeleteConfirmDialog(
            title = "Hapus Transaksi Kas",
            message = "Yakin ingin menghapus transaksi \"${tx.judul}\" (${FinanceReportHelper.formatRupiah(tx.nominal)})?",
            onConfirm = {
                val id = tx.id
                deletingCashTx = null
                onDeleteCashTransaction(id) {}
            },
            onDismiss = { deletingCashTx = null }
        )
    }
}

private fun stepMonthString(ym: String, deltaMonths: Int): String {
    val parts = ym.split("-")
    val cal = Calendar.getInstance()
    val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, deltaMonths)
    return FinanceReportHelper.currentBulanTahun(cal)
}

private fun stepDayString(dmy: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("dd-MM-yyyy", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(dmy) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    return fmt.format(cal.time)
}
