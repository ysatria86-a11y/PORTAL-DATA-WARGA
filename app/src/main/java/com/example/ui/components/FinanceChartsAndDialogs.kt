package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.finance.FinanceMediaAndExportHelper
import com.example.data.letters.QrAndPdfGenerator
import com.example.data.model.CashCategory
import com.example.data.model.CashFlowChartPoint
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentMethod
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinanceReportHelper
import com.example.data.model.Household
import com.example.data.model.TreasurerVerifyStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max

@Composable
fun CashFlowBarChartCard(
    chartPoints: List<CashFlowChartPoint>,
    periodLabel: String,
    modifier: Modifier = Modifier
) {
    val incomeColor = MaterialTheme.colorScheme.secondary
    val expenseColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(chartPoints) {
        max(
            1L,
            chartPoints.maxOfOrNull { max(it.pemasukan, it.pengeluaran) } ?: 1L
        )
    }
    val hasAnyActivity = remember(chartPoints) {
        chartPoints.any { it.pemasukan > 0L || it.pengeluaran > 0L }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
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
                        text = "Grafik Pemasukan & Pengeluaran",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Periode: $periodLabel (Pengeluaran sah disetujui Ketua RT)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = incomeColor, label = "Pemasukan")
                ChartLegendDot(color = expenseColor, label = "Pengeluaran")
            }

            if (!hasAnyActivity) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada data pemasukan atau pengeluaran disetujui pada periode ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .testTag("cash_flow_bar_chart")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val topPad = 14.dp.toPx()
                        val bottomPad = 6.dp.toPx()
                        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
                        val stepCount = 3
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        for (i in 0..stepCount) {
                            val yLine = topPad + (chartH * i / stepCount)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, yLine),
                                end = Offset(size.width, yLine),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (i < stepCount) dashEffect else null
                            )
                        }

                        val count = chartPoints.size.coerceAtLeast(1)
                        val groupWidth = size.width / count
                        val barWidth = (groupWidth * 0.24f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                        val gapBetweenBars = (groupWidth * 0.08f).coerceAtLeast(4.dp.toPx())

                        chartPoints.forEachIndexed { idx, point ->
                            val centerX = groupWidth * idx + groupWidth / 2f
                            val inHeight = if (point.pemasukan > 0L) {
                                ((point.pemasukan.toFloat() / maxVal.toFloat()) * chartH).coerceAtLeast(6.dp.toPx())
                            } else 0f
                            val outHeight = if (point.pengeluaran > 0L) {
                                ((point.pengeluaran.toFloat() / maxVal.toFloat()) * chartH).coerceAtLeast(6.dp.toPx())
                            } else 0f

                            if (inHeight > 0f) {
                                drawRoundRect(
                                    color = incomeColor,
                                    topLeft = Offset(
                                        x = centerX - gapBetweenBars / 2f - barWidth,
                                        y = topPad + chartH - inHeight
                                    ),
                                    size = Size(barWidth, inHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                            if (outHeight > 0f) {
                                drawRoundRect(
                                    color = expenseColor,
                                    topLeft = Offset(
                                        x = centerX + gapBetweenBars / 2f,
                                        y = topPad + chartH - outHeight
                                    ),
                                    size = Size(barWidth, outHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    chartPoints.forEach { point ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = point.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = compactRupiah(point.pemasukan),
                                style = MaterialTheme.typography.labelSmall,
                                color = incomeColor,
                                maxLines = 1
                            )
                            Text(
                                text = compactRupiah(point.pengeluaran),
                                style = MaterialTheme.typography.labelSmall,
                                color = expenseColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun compactRupiah(amount: Long): String {
    return when {
        amount <= 0L -> "-"
        amount >= 1_000_000L -> String.format(Locale("id", "ID"), "%.1fjt", amount / 1_000_000.0)
        amount >= 1_000L -> "${amount / 1_000L}rb"
        else -> "$amount"
    }
}

@Composable
fun PhotoProofViewerDialog(
    title: String,
    fileName: String,
    base64: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(base64) {
        FinanceMediaAndExportHelper.decodeBase64ToBitmap(base64)?.asImageBitmap()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (fileName.isNotBlank()) {
                            Text(
                                text = fileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup pratinjau foto")
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Foto bukti $title",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Text(
                        text = "Foto bukti tidak dapat ditampilkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Tutup")
                }
            }
        }
    }
}

@Composable
fun DuesConfigDialog(
    initial: DuesConfig,
    isBusy: Boolean,
    onSave: (DuesConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var bulanan by remember(initial) { mutableStateOf(initial.tarifBulanan.toString()) }
    var keamanan by remember(initial) { mutableStateOf(initial.tarifKeamanan.toString()) }
    var kebersihan by remember(initial) { mutableStateOf(initial.tarifKebersihan.toString()) }
    var sosial by remember(initial) { mutableStateOf(initial.tarifSosial.toString()) }
    var kegiatan by remember(initial) { mutableStateOf(initial.tarifKegiatan.toString()) }
    var jatuhTempo by remember(initial) { mutableStateOf(initial.jatuhTempoHari.toString()) }
    var bankInfo by remember(initial) { mutableStateOf(initial.namaBankRekening) }
    var qrisOrLink by remember(initial) { mutableStateOf(initial.qrisPayloadOrLink) }
    var bendahara by remember(initial) { mutableStateOf(initial.namaBendahara) }
    var ketuaRt by remember(initial) { mutableStateOf(initial.namaKetuaRt) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Pengaturan Tarif Iuran & Pembayaran",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                Text(
                    text = "Nominal tiap jenis iuran dapat diatur pengurus untuk tagihan otomatis bulanan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RupiahInputField(label = "Nominal Iuran Bulanan (Rp)", value = bulanan, onValueChange = { bulanan = it })
                RupiahInputField(label = "Nominal Iuran Keamanan (Rp)", value = keamanan, onValueChange = { keamanan = it })
                RupiahInputField(label = "Nominal Iuran Kebersihan (Rp)", value = kebersihan, onValueChange = { kebersihan = it })
                RupiahInputField(label = "Nominal Iuran Sosial (Rp)", value = sosial, onValueChange = { sosial = it })
                RupiahInputField(label = "Nominal Iuran Khusus Kegiatan (Rp)", value = kegiatan, onValueChange = { kegiatan = it })

                OutlinedTextField(
                    value = jatuhTempo,
                    onValueChange = { raw -> jatuhTempo = raw.filter { it.isDigit() }.take(2) },
                    label = { Text("Tanggal Jatuh Tempo Setiap Bulan (1-28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bankInfo,
                    onValueChange = { bankInfo = it },
                    label = { Text("Rekening Bank Bendahara RT") },
                    placeholder = { Text("Contoh: BCA 1234-5678-90 a.n. Bendahara RT 02") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = qrisOrLink,
                    onValueChange = { qrisOrLink = it },
                    label = { Text("Tautan Payment Gateway / Payload QRIS (Opsional)") },
                    placeholder = { Text("https://... atau string QRIS resmi RT") },
                    supportingText = {
                        Text("Jika diisi tautan/QRIS resmi, opsi QRIS & Payment Gateway aktif otomatis.")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bendahara,
                    onValueChange = { bendahara = it },
                    label = { Text("Nama Bendahara RT") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = ketuaRt,
                    onValueChange = { ketuaRt = it },
                    label = { Text("Nama Ketua RT (Penyetuju Pengeluaran)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onSave(
                                initial.copy(
                                    tarifBulanan = bulanan.toLongOrNull() ?: initial.tarifBulanan,
                                    tarifKeamanan = keamanan.toLongOrNull() ?: initial.tarifKeamanan,
                                    tarifKebersihan = kebersihan.toLongOrNull() ?: initial.tarifKebersihan,
                                    tarifSosial = sosial.toLongOrNull() ?: initial.tarifSosial,
                                    tarifKegiatan = kegiatan.toLongOrNull() ?: initial.tarifKegiatan,
                                    jatuhTempoHari = (jatuhTempo.toIntOrNull() ?: 10).coerceIn(1, 28),
                                    namaBankRekening = bankInfo,
                                    qrisPayloadOrLink = qrisOrLink,
                                    namaBendahara = bendahara,
                                    namaKetuaRt = ketuaRt
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_dues_config_button")
                    ) {
                        Text("Simpan Tarif")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CashTransactionFormDialog(
    initial: CashTransaction?,
    config: DuesConfig,
    households: List<Household>,
    isBusy: Boolean,
    onSave: (CashTransaction) -> Unit,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var flowType by remember(initial) {
        mutableStateOf(initial?.tipeEnum() ?: CashFlowType.PEMASUKAN)
    }
    var category by remember(initial) {
        mutableStateOf(
            initial?.kategoriEnum() ?: CashCategory.forFlowType(flowType).first()
        )
    }
    var judul by remember(initial) { mutableStateOf(initial?.judul ?: "") }
    var nominalText by remember(initial) { mutableStateOf(if (initial != null && initial.nominal > 0L) initial.nominal.toString() else "") }
    var tanggal by remember(initial) {
        mutableStateOf(initial?.tanggalTransaksi ?: FinanceReportHelper.currentTanggalDdMmYyyy())
    }
    var picNama by remember(initial) {
        mutableStateOf(initial?.picNama ?: config.namaBendahara)
    }
    var deskripsi by remember(initial) { mutableStateOf(initial?.deskripsi ?: "") }
    var approvalStatus by remember(initial) {
        mutableStateOf(
            initial?.persetujuanEnum()
                ?: if (flowType == CashFlowType.PEMASUKAN) ExpenseApprovalStatus.DISETUJUI else ExpenseApprovalStatus.MENUNGGU
        )
    }
    var selectedKkId by remember(initial) { mutableStateOf(initial?.terkaitKkId ?: "") }
    var showKkDropdown by remember { mutableStateOf(false) }

    var proofName by remember(initial) { mutableStateOf(initial?.buktiFotoNama ?: "") }
    var proofBase64 by remember(initial) { mutableStateOf(initial?.buktiFotoBase64 ?: "") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    FinanceMediaAndExportHelper.encodeUriToCompressedBase64(context, uri)
                }
                res.onSuccess { encoded ->
                    proofName = encoded.fileName
                    proofBase64 = encoded.base64
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Gagal memproses foto bukti.")
                }
            }
        }
    }

    val categoriesForFlow = remember(flowType) { CashCategory.forFlowType(flowType) }
    val proofBitmap = remember(proofBase64) {
        FinanceMediaAndExportHelper.decodeBase64ToBitmap(proofBase64)?.asImageBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) "Catat Transaksi Kas RT" else "Edit Transaksi Kas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                // Pemasukan / Pengeluaran Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CashFlowType.entries.forEach { type ->
                        val selected = flowType == type
                        FilterChip(
                            selected = selected,
                            onClick = {
                                flowType = type
                                category = CashCategory.forFlowType(type).first()
                                if (initial == null) {
                                    approvalStatus = if (type == CashFlowType.PEMASUKAN) {
                                        ExpenseApprovalStatus.DISETUJUI
                                    } else {
                                        ExpenseApprovalStatus.MENUNGGU
                                    }
                                }
                            },
                            label = { Text(type.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tx_type_${type.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Kategori ${flowType.label}:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoriesForFlow.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul / Uraian Transaksi *") },
                    placeholder = { Text("Contoh: Honor Kebersihan / Sumbangan Pos Kamling") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_judul_input")
                )

                RupiahInputField(
                    label = "Nominal Transaksi (Rp) *",
                    value = nominalText,
                    onValueChange = { nominalText = it },
                    modifier = Modifier.testTag("tx_nominal_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        label = { Text("Tanggal (DD-MM-YYYY)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = picNama,
                        onValueChange = { picNama = it },
                        label = { Text("Petugas / PIC") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (households.isNotEmpty()) {
                    Box {
                        val kkLabel = households.firstOrNull { it.id == selectedKkId }
                            ?.let { "Rumah ${it.nomorRumah} • ${it.kepalaKeluarga}" }
                            ?: "Tidak dikaitkan ke KK tertentu"
                        OutlinedButton(
                            onClick = { showKkDropdown = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(kkLabel, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showKkDropdown,
                            onDismissRequest = { showKkDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Tidak dikaitkan ke KK tertentu") },
                                onClick = {
                                    selectedKkId = ""
                                    showKkDropdown = false
                                }
                            )
                            households.forEach { kk ->
                                DropdownMenuItem(
                                    text = { Text("Rumah ${kk.nomorRumah} • ${kk.kepalaKeluarga}") },
                                    onClick = {
                                        selectedKkId = kk.id
                                        showKkDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Catatan / Keterangan Tambahan") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (flowType == CashFlowType.PENGELUARAN) {
                    Text(
                        text = "Persetujuan Pengeluaran oleh Ketua RT:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExpenseApprovalStatus.entries.forEach { st ->
                            FilterChip(
                                selected = approvalStatus == st,
                                onClick = { approvalStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                // Zero-permission Photo Picker for Bukti Transaksi
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Foto Bukti / Nota Transaksi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (proofBitmap != null) {
                            Image(
                                bitmap = proofBitmap,
                                contentDescription = "Pratinjau foto bukti transaksi",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = proofName.ifBlank { "bukti_transaksi.jpg" },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = {
                                        proofName = ""
                                        proofBase64 = ""
                                    }
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hapus")
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_tx_proof_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (proofBitmap == null) "Unggah Foto Bukti / Nota" else "Ganti Foto Bukti")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    val parsedNominal = nominalText.toLongOrNull() ?: 0L
                    Button(
                        onClick = {
                            val bulan = FinanceReportHelper.extractBulanTahunFromDate(tanggal)
                                .ifBlank { FinanceReportHelper.currentBulanTahun() }
                            val finalStatus = if (flowType == CashFlowType.PEMASUKAN) {
                                ExpenseApprovalStatus.DISETUJUI
                            } else {
                                approvalStatus
                            }
                            onSave(
                                CashTransaction(
                                    id = initial?.id ?: "",
                                    userId = initial?.userId ?: "",
                                    tipe = flowType.label,
                                    kategori = category.label,
                                    judul = judul.trim(),
                                    deskripsi = deskripsi.trim(),
                                    nominal = parsedNominal,
                                    tanggalTransaksi = tanggal.trim(),
                                    bulanTahun = bulan,
                                    picNama = picNama.trim(),
                                    terkaitKkId = selectedKkId,
                                    terkaitDuesId = initial?.terkaitDuesId ?: "",
                                    statusPersetujuan = finalStatus.label,
                                    disetujuiOleh = if (finalStatus == ExpenseApprovalStatus.DISETUJUI) {
                                        config.namaKetuaRt
                                    } else "",
                                    buktiFotoNama = proofName,
                                    buktiFotoBase64 = proofBase64,
                                    sampleData = false
                                )
                            )
                        },
                        enabled = !isBusy && judul.isNotBlank() && parsedNominal > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_cash_tx_button")
                    ) {
                        Text("Simpan Transaksi")
                    }
                }
            }
        }
    }
}

@Composable
fun DuesPaymentDialog(
    dues: DuesRecord,
    config: DuesConfig,
    isBusy: Boolean,
    onSubmitPayment: (
        deltaNominal: Long,
        metodeBayar: String,
        tanggalBayar: String,
        buktiNama: String,
        buktiBase64: String,
        verifiedImmediately: Boolean,
        catatKeBukuKas: Boolean
    ) -> Unit,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    canDirectVerify: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sisa = remember(dues) { dues.sisaTagihan().coerceAtLeast(1L) }

    var bayarNominalText by remember(dues) { mutableStateOf(sisa.toString()) }
    var method by remember(dues) { mutableStateOf(DuesPaymentMethod.TUNAI) }
    var tanggalBayar by remember(dues) { mutableStateOf(FinanceReportHelper.currentTanggalDdMmYyyy()) }
    var verifyNow by remember(dues, canDirectVerify) { mutableStateOf(canDirectVerify) }
    var autoCashBook by remember(dues, canDirectVerify) { mutableStateOf(canDirectVerify) }
    var proofName by remember(dues) { mutableStateOf(dues.buktiTransferNama) }
    var proofBase64 by remember(dues) { mutableStateOf(dues.buktiTransferBase64) }

    val proofBitmap = remember(proofBase64) {
        FinanceMediaAndExportHelper.decodeBase64ToBitmap(proofBase64)?.asImageBitmap()
    }
    val qrisBitmap = remember(config.qrisPayloadOrLink, dues.id) {
        if (config.qrisPayloadOrLink.isNotBlank()) {
            QrAndPdfGenerator.generateQrBitmap(config.qrisPayloadOrLink, 280)?.asImageBitmap()
        } else null
    }

    val transferPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    FinanceMediaAndExportHelper.encodeUriToCompressedBase64(context, uri)
                }
                res.onSuccess { encoded ->
                    proofName = encoded.fileName
                    proofBase64 = encoded.base64
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Gagal memproses foto bukti transfer.")
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "Catat Pembayaran Iuran",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${dues.kepalaKeluarga} (Rumah ${dues.nomorRumah})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${dues.jenisIuranEnum().label} • ${FinanceReportHelper.formatBulanLabel(dues.bulanTahun)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tagihan: ${FinanceReportHelper.formatRupiah(dues.nominal)} • Sisa: ${FinanceReportHelper.formatRupiah(dues.sisaTagihan())}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { bayarNominalText = dues.sisaTagihan().coerceAtLeast(0L).toString() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Lunasi Sisa", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val half = (dues.sisaTagihan() / 2L).coerceAtLeast(1000L)
                            bayarNominalText = half.toString()
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Bayar Sebagian", maxLines = 1)
                    }
                }

                RupiahInputField(
                    label = "Nominal Dibayar Kali Ini (Rp)",
                    value = bayarNominalText,
                    onValueChange = { bayarNominalText = it },
                    modifier = Modifier.testTag("dues_pay_nominal_input")
                )

                Text(
                    text = "Metode Pembayaran:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DuesPaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = {
                                method = m
                                if (m == DuesPaymentMethod.TRANSFER) {
                                    verifyNow = false
                                }
                            },
                            label = { Text(m.label) }
                        )
                    }
                }

                if (method == DuesPaymentMethod.TRANSFER) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Transfer ke rekening RT:\n${config.namaBankRekening.ifBlank { "Belum diatur di Pengaturan Tarif" }}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else if (method == DuesPaymentMethod.QRIS) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (config.qrisPayloadOrLink.isBlank()) {
                                Text(
                                    text = "Tautan Payment Gateway / QRIS belum dikonfigurasi. Atur melalui tombol 'Atur Tarif & QRIS' di halaman Iuran.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                if (qrisBitmap != null) {
                                    Image(
                                        bitmap = qrisBitmap,
                                        contentDescription = "QRIS / Payment Gateway RT 02",
                                        modifier = Modifier
                                            .size(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .padding(6.dp)
                                    )
                                }
                                if (config.qrisPayloadOrLink.startsWith("http", ignoreCase = true)) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(config.qrisPayloadOrLink))
                                                )
                                            }.onFailure {
                                                onNotify("Tidak ada browser untuk membuka tautan pembayaran.")
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buka Payment Gateway")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = tanggalBayar,
                    onValueChange = { tanggalBayar = it },
                    label = { Text("Tanggal Pembayaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Upload Bukti Transfer
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bukti Transfer / Struk Pembayaran",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (proofBitmap != null) {
                            Image(
                                bitmap = proofBitmap,
                                contentDescription = "Pratinjau bukti transfer",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                transferPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_dues_proof_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (proofBitmap == null) "Upload Bukti Transfer" else "Ganti Bukti Transfer")
                        }
                    }
                }

                if (canDirectVerify) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verifikasi Langsung Bendahara", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (verifyNow) "Status langsung Sah Bendahara" else "Masuk antrean cek Bendahara",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = verifyNow, onCheckedChange = { verifyNow = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Catat Otomatis ke Buku Kas RT", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Menambah Pemasukan kas secara otomatis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = autoCashBook, onCheckedChange = { autoCashBook = it })
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pembayaran warga akan masuk antrean verifikasi Bendahara RT.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val parsedNominal = bayarNominalText.toLongOrNull() ?: 0L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onSubmitPayment(
                                parsedNominal,
                                method.label,
                                tanggalBayar,
                                proofName,
                                proofBase64,
                                verifyNow,
                                autoCashBook
                            )
                        },
                        enabled = !isBusy && parsedNominal > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_dues_payment_button")
                    ) {
                        Text("Simpan Bayar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuesBillCreateDialog(
    households: List<Household>,
    config: DuesConfig,
    defaultMonth: String,
    isBusy: Boolean,
    onGenerateAllKk: (bulanTahun: String, jenisIuran: DuesType, nominal: Long) -> Unit,
    onCreateSingleKk: (DuesRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var bulkMode by remember { mutableStateOf(true) }
    var bulanTahun by remember { mutableStateOf(defaultMonth) }
    var selectedType by remember { mutableStateOf(DuesType.BULANAN) }
    var nominalText by remember(config) { mutableStateOf(config.tarifFor(DuesType.BULANAN).toString()) }
    var selectedKk by remember(households) { mutableStateOf(households.firstOrNull()) }
    var showKkMenu by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terbitkan Tagihan Iuran Warga",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = bulkMode,
                        onClick = { bulkMode = true },
                        label = { Text("Semua KK (${households.size})") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !bulkMode,
                        onClick = { bulkMode = false },
                        label = { Text("Pilih 1 KK") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = bulanTahun,
                    onValueChange = { bulanTahun = it },
                    label = { Text("Periode Bulan (Format YYYY-MM)") },
                    placeholder = { Text("2026-11") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Pilih Jenis Iuran:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DuesType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                nominalText = config.tarifFor(type).toString()
                            },
                            label = { Text(type.label) }
                        )
                    }
                }

                if (!bulkMode) {
                    Box {
                        val kkText = selectedKk?.let { "Rumah ${it.nomorRumah} • ${it.kepalaKeluarga}" }
                            ?: "Belum ada data KK terdaftar"
                        OutlinedButton(
                            onClick = { showKkMenu = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(kkText, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showKkMenu,
                            onDismissRequest = { showKkMenu = false }
                        ) {
                            households.forEach { kk ->
                                DropdownMenuItem(
                                    text = { Text("Rumah ${kk.nomorRumah} • ${kk.kepalaKeluarga}") },
                                    onClick = {
                                        selectedKk = kk
                                        showKkMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                RupiahInputField(
                    label = "Nominal Tagihan per KK (Rp)",
                    value = nominalText,
                    onValueChange = { nominalText = it }
                )

                val parsedNominal = nominalText.toLongOrNull() ?: 0L
                val isMonthValid = Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(bulanTahun.trim())

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            if (bulkMode) {
                                onGenerateAllKk(bulanTahun.trim(), selectedType, parsedNominal)
                            } else {
                                val kk = selectedKk ?: return@Button
                                onCreateSingleKk(
                                    DuesRecord(
                                        householdId = kk.id,
                                        nomorKk = kk.nomorKk,
                                        kepalaKeluarga = kk.kepalaKeluarga,
                                        nomorRumah = kk.nomorRumah,
                                        bulanTahun = bulanTahun.trim(),
                                        jenisIuran = selectedType.label,
                                        nominal = parsedNominal,
                                        nominalDibayar = 0L,
                                        statusBayar = DuesPaymentStatus.BELUM_LUNAS.label,
                                        verifikasiBendahara = TreasurerVerifyStatus.BELUM.label,
                                        catatan = "Tagihan ${selectedType.label} periode ${FinanceReportHelper.formatBulanLabel(bulanTahun.trim())}"
                                    )
                                )
                            }
                        },
                        enabled = !isBusy && parsedNominal > 0L && isMonthValid && (bulkMode || selectedKk != null) && households.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("submit_generate_dues_button")
                    ) {
                        Text(if (bulkMode) "Terbitkan Semua" else "Simpan Tagihan")
                    }
                }
            }
        }
    }
}

@Composable
private fun RupiahInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = value.toLongOrNull() ?: 0L
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(10)) },
        label = { Text(label) },
        supportingText = {
            Text(
                text = if (parsed > 0L) FinanceReportHelper.formatRupiah(parsed) else "Masukkan angka nominal",
                color = MaterialTheme.colorScheme.tertiary
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}
