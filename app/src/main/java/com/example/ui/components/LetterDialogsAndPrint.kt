package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.finance.FinanceMediaAndExportHelper
import com.example.data.letters.QrAndPdfGenerator
import com.example.data.model.CoverLetter
import com.example.data.model.Household
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSignatureHelper
import com.example.data.model.LetterSignerAuthority
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.data.model.Resident
import com.example.ui.theme.MonoNumberStyle

fun letterTypeIcon(type: LetterType): ImageVector = when (type) {
    LetterType.KTP -> Icons.Filled.Badge
    LetterType.KK -> Icons.Filled.FamilyRestroom
    LetterType.DOMISILI -> Icons.Filled.Home
    LetterType.SKTM -> Icons.Filled.VolunteerActivism
    LetterType.USAHA -> Icons.Filled.Storefront
    LetterType.SKCK -> Icons.Filled.Gavel
    LetterType.KELAHIRAN -> Icons.Filled.ChildCare
    LetterType.KEMATIAN -> Icons.Filled.LocalFlorist
    LetterType.PINDAH -> Icons.Filled.DirectionsWalk
    LetterType.BELUM_MENIKAH -> Icons.Filled.FavoriteBorder
    LetterType.UMUM -> Icons.Filled.Description
}

fun shareCoverLetterText(
    context: Context,
    letter: CoverLetter,
    config: LetterTemplateConfig = LetterTemplateConfig(),
    onNotify: (String) -> Unit
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${letter.jenisSurat} - ${letter.namaWarga}")
        putExtra(Intent.EXTRA_TEXT, letter.toShareText(config))
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Surat ${config.rtLabel}"))
    } catch (_: ActivityNotFoundException) {
        onNotify("Tidak ada aplikasi berbagi yang tersedia di perangkat ini.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverLetterFormDialog(
    initial: CoverLetter?,
    initialSubmissionMode: LetterSubmissionMode,
    preselectedResident: Resident?,
    existingLetters: List<CoverLetter>,
    letterConfig: LetterTemplateConfig,
    residents: List<Resident>,
    households: List<Household>,
    isBusy: Boolean,
    onSave: (CoverLetter) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)

    val context = LocalContext.current
    val isEdit = initial != null && initial.id.isNotBlank()
    val kkById = remember(households) { households.associateBy { it.id } }
    val kkByNo = remember(households) { households.associateBy { it.nomorKk } }

    fun resolveAlamat(res: Resident): String {
        val linkedKk = kkById[res.kkId] ?: kkByNo[res.nomorKk]
        val noRumah = res.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
        val baseAlamat = linkedKk?.alamat?.takeIf { it.isNotBlank() }
            ?: "Jl. Pasir Kuda No. ${noRumah.ifBlank { "-" }}, ${letterConfig.rtLabel} ${letterConfig.rwLabel} ${letterConfig.kelurahan}"
        return if (linkedKk != null && noRumah.isNotBlank() && !baseAlamat.contains(noRumah, ignoreCase = true)) {
            "$baseAlamat (No. $noRumah)"
        } else {
            baseAlamat
        }
    }

    val initialRes = preselectedResident ?: residents.firstOrNull { it.id == initial?.residentId }
    var selectedResidentId by remember(initial, preselectedResident) {
        mutableStateOf(initial?.residentId ?: preselectedResident?.id ?: "")
    }
    var showResidentPicker by remember { mutableStateOf(false) }
    var residentQuery by remember { mutableStateOf("") }

    var submissionMode by remember(initial, initialSubmissionMode) {
        mutableStateOf(initial?.submissionModeEnum() ?: initialSubmissionMode)
    }
    var selectedType by remember(initial) {
        mutableStateOf(initial?.letterTypeEnum() ?: LetterType.KTP)
    }
    var nomorSurat by remember(initial, letterConfig) {
        mutableStateOf(
            initial?.nomorSurat?.ifBlank {
                LetterSignatureHelper.generateNextLetterNumber(
                    existingLetters = existingLetters,
                    kodeSuratWilayah = letterConfig.kodeSuratWilayah
                )
            } ?: LetterSignatureHelper.generateNextLetterNumber(
                existingLetters = existingLetters,
                kodeSuratWilayah = letterConfig.kodeSuratWilayah
            )
        )
    }
    var tanggalSurat by remember(initial) {
        mutableStateOf(
            initial?.tanggalSurat?.ifBlank { LetterSignatureHelper.formatIndonesianDate() }
                ?: LetterSignatureHelper.formatIndonesianDate()
        )
    }
    var namaWarga by remember(initial, preselectedResident) {
        mutableStateOf(initial?.namaWarga ?: preselectedResident?.namaLengkap ?: "")
    }
    var nik by remember(initial, preselectedResident) {
        mutableStateOf(initial?.nik ?: preselectedResident?.nik ?: "")
    }
    var nomorKk by remember(initial, preselectedResident) {
        mutableStateOf(initial?.nomorKk ?: preselectedResident?.nomorKk ?: "")
    }
    var tempatTanggalLahir by remember(initial, preselectedResident) {
        mutableStateOf(
            initial?.tempatTanggalLahir ?: preselectedResident?.let {
                listOf(it.tempatLahir, it.tanggalLahir).filter { s -> s.isNotBlank() }.joinToString(", ")
            } ?: ""
        )
    }
    var jenisKelamin by remember(initial, preselectedResident) {
        mutableStateOf(initial?.jenisKelamin ?: preselectedResident?.jenisKelamin ?: "Laki-laki")
    }
    var agama by remember(initial, preselectedResident) {
        mutableStateOf(initial?.agama ?: preselectedResident?.agama ?: "Islam")
    }
    var statusPerkawinan by remember(initial, preselectedResident) {
        mutableStateOf(initial?.statusPerkawinan ?: preselectedResident?.statusPerkawinan ?: "Belum Kawin")
    }
    var pekerjaan by remember(initial, preselectedResident) {
        mutableStateOf(initial?.pekerjaan ?: preselectedResident?.pekerjaan ?: "")
    }
    var alamat by remember(initial, preselectedResident) {
        mutableStateOf(initial?.alamat ?: preselectedResident?.let { resolveAlamat(it) } ?: "")
    }
    var keperluan by remember(initial) {
        mutableStateOf(initial?.keperluan ?: selectedType.defaultPurpose)
    }
    var isiSurat by remember(initial, letterConfig) {
        mutableStateOf(
            initial?.isiSurat?.ifBlank { letterConfig.resolveBodyTemplate(selectedType) }
                ?: letterConfig.resolveBodyTemplate(selectedType)
        )
    }

    var signerAuthority by remember(initial) {
        mutableStateOf(initial?.signerAuthorityEnum() ?: LetterSignerAuthority.KETUA_RT)
    }
    var penandatanganNama by remember(initial, letterConfig) {
        mutableStateOf(
            initial?.penandatanganNama?.ifBlank { signerAuthority.defaultNama(letterConfig) }
                ?: signerAuthority.defaultNama(letterConfig)
        )
    }
    var penandatanganJabatan by remember(initial, letterConfig) {
        mutableStateOf(
            initial?.penandatanganJabatan?.ifBlank { signerAuthority.defaultJabatan(letterConfig) }
                ?: signerAuthority.defaultJabatan(letterConfig)
        )
    }

    var lampiranNama by remember(initial) { mutableStateOf(initial?.lampiranNama ?: "") }
    var lampiranBase64 by remember(initial) { mutableStateOf(initial?.lampiranBase64 ?: "") }
    val attachmentBitmap = remember(lampiranBase64) {
        FinanceMediaAndExportHelper.decodeBase64ToBitmap(lampiranBase64)
    }

    var approveAndSignNow by remember(initial, initialSubmissionMode) {
        mutableStateOf(
            if (initial != null) {
                initial.approvalStatusEnum() == LetterApprovalStatus.DISETUJUI && initial.signedDigital
            } else {
                initialSubmissionMode == LetterSubmissionMode.PENGURUS
            }
        )
    }
    var formError by remember { mutableStateOf<String?>(null) }

    val pickDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            FinanceMediaAndExportHelper.encodeUriToCompressedBase64(context, uri)
                .onSuccess { encoded ->
                    lampiranNama = encoded.fileName
                    lampiranBase64 = encoded.base64
                    formError = null
                }
                .onFailure { err ->
                    formError = "Gagal memproses foto persyaratan: ${err.localizedMessage}"
                }
        }
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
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
                            text = when {
                                isEdit -> "Edit Surat ${letterConfig.rtLabel}"
                                submissionMode == LetterSubmissionMode.ONLINE_WARGA -> "Pengajuan Surat Online Warga"
                                else -> "Buat Surat Otomatis (${letterConfig.rtLabel})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (submissionMode == LetterSubmissionMode.ONLINE_WARGA) {
                                "Ajukan online dengan dokumen syarat; menunggu ACC Ketua RT"
                            } else {
                                "11 template surat, nomor otomatis, & pengesahan QR sesuai kewenangan"
                            },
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
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Kanal Pengajuan
                    Text(
                        text = "Kanal Pengajuan Surat",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LetterSubmissionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = submissionMode == mode,
                                onClick = {
                                    submissionMode = mode
                                    if (!isEdit) {
                                        approveAndSignNow = (mode == LetterSubmissionMode.PENGURUS)
                                    }
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // 1. Citizen Selector Card (Auto-pull from Resident DB)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = "Tarik Data dari Database Warga",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (selectedResidentId.isNotBlank() || initialRes != null) {
                                    Text(
                                        text = "Terhubung DB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Button(
                                onClick = { showResidentPicker = !showResidentPicker },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_resident_for_letter_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (namaWarga.isBlank()) {
                                        "Pilih Warga (${residents.size} tersedia)"
                                    } else {
                                        "Ganti Warga: $namaWarga"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (showResidentPicker) {
                                OutlinedTextField(
                                    value = residentQuery,
                                    onValueChange = { residentQuery = it },
                                    label = { Text("Cari Nama atau NIK Warga") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("picker_resident_search")
                                )
                                val matchedResidents = remember(residents, residentQuery) {
                                    val q = residentQuery.trim().lowercase()
                                    residents.filter {
                                        q.isEmpty() ||
                                            it.namaLengkap.lowercase().contains(q) ||
                                            it.nik.contains(q) ||
                                            it.nomorRumah.lowercase().contains(q)
                                    }.take(8)
                                }
                                if (matchedResidents.isEmpty()) {
                                    Text(
                                        text = "Tidak ada warga yang cocok.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        matchedResidents.forEach { res ->
                                            Surface(
                                                onClick = {
                                                    selectedResidentId = res.id
                                                    namaWarga = res.namaLengkap
                                                    nik = res.nik
                                                    nomorKk = res.nomorKk
                                                    tempatTanggalLahir = listOf(res.tempatLahir, res.tanggalLahir)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(", ")
                                                    jenisKelamin = res.jenisKelamin
                                                    agama = res.agama
                                                    statusPerkawinan = res.statusPerkawinan
                                                    pekerjaan = res.pekerjaan
                                                    alamat = resolveAlamat(res)
                                                    showResidentPicker = false
                                                    formError = null
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("pick_resident_item_${res.id}")
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = res.namaLengkap,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "NIK: ${res.nik} • Rumah ${res.nomorRumah.ifBlank { "-" }}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. 11 Template Jenis Surat
                    Text(
                        text = "Template Jenis Surat (11 Pilihan)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LetterType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = {
                                    val prevDefaultPurpose = selectedType.defaultPurpose
                                    val prevDefaultBody = letterConfig.resolveBodyTemplate(selectedType)
                                    selectedType = type
                                    if (keperluan.isBlank() || keperluan == prevDefaultPurpose) {
                                        keperluan = type.defaultPurpose
                                    }
                                    if (isiSurat.isBlank() || isiSurat == prevDefaultBody) {
                                        isiSurat = letterConfig.resolveBodyTemplate(type)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = letterTypeIcon(type),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(type.shortLabel) },
                                modifier = Modifier.testTag("template_${type.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = nomorSurat,
                            onValueChange = { if (it.length <= 60) nomorSurat = it },
                            label = { Text("Nomor Surat Otomatis *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("letter_nomor_input")
                        )
                        OutlinedTextField(
                            value = tanggalSurat,
                            onValueChange = { if (it.length <= 40) tanggalSurat = it },
                            label = { Text("Tanggal Surat *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("letter_tanggal_input")
                        )
                    }

                    OutlinedTextField(
                        value = namaWarga,
                        onValueChange = { if (it.length <= 120) namaWarga = it },
                        label = { Text("Nama Lengkap Warga *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("letter_nama_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = nik,
                            onValueChange = { if (it.length <= 20) nik = it },
                            label = { Text("NIK *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("letter_nik_input")
                        )
                        OutlinedTextField(
                            value = nomorKk,
                            onValueChange = { if (it.length <= 20) nomorKk = it },
                            label = { Text("Nomor KK") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = tempatTanggalLahir,
                            onValueChange = { if (it.length <= 120) tempatTanggalLahir = it },
                            label = { Text("Tempat / Tgl Lahir") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = pekerjaan,
                            onValueChange = { if (it.length <= 80) pekerjaan = it },
                            label = { Text("Pekerjaan") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = alamat,
                        onValueChange = { if (it.length <= 240) alamat = it },
                        label = { Text("Alamat Domisili *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("letter_alamat_input")
                    )

                    OutlinedTextField(
                        value = keperluan,
                        onValueChange = { if (it.length <= 400) keperluan = it },
                        label = { Text("Keperluan / Keterangan Surat *") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("letter_keperluan_input")
                    )

                    // Editable Body Template section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Isi Template Surat (Dapat Diedit)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = { isiSurat = letterConfig.resolveBodyTemplate(selectedType) }
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset Standar")
                        }
                    }
                    OutlinedTextField(
                        value = isiSurat,
                        onValueChange = { if (it.length <= 1600) isiSurat = it },
                        label = { Text("Redaksi Paragraf Surat") },
                        supportingText = {
                            Text("Placeholder otomatis: {RT_RW}, {KELURAHAN}, {KECAMATAN}, {KOTA}, {NAMA}, {KEPERLUAN}")
                        },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("letter_body_template_input")
                    )

                    // Upload Dokumen Persyaratan (Zero-permission Photo Picker)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Upload Dokumen Persyaratan",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (lampiranBase64.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            lampiranNama = ""
                                            lampiranBase64 = ""
                                        }
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hapus")
                                    }
                                }
                            }
                            Text(
                                text = selectedType.requiredDocsHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    pickDocLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("upload_letter_requirement_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (lampiranNama.isNotBlank()) "Ganti Foto: $lampiranNama" else "Pilih Foto Persyaratan (KTP / KK / Berkas)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (attachmentBitmap != null) {
                                Image(
                                    bitmap = attachmentBitmap.asImageBitmap(),
                                    contentDescription = "Lampiran persyaratan $lampiranNama",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }

                    // Kewenangan Penandatangan
                    Text(
                        text = "Kewenangan Penandatangan Tingkat RT",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LetterSignerAuthority.entries.forEach { auth ->
                            FilterChip(
                                selected = signerAuthority == auth,
                                onClick = {
                                    signerAuthority = auth
                                    penandatanganNama = auth.defaultNama(letterConfig)
                                    penandatanganJabatan = auth.defaultJabatan(letterConfig)
                                },
                                label = { Text(auth.label) },
                                modifier = Modifier.testTag("signer_auth_${auth.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = signerAuthority.scopeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = penandatanganNama,
                            onValueChange = { if (it.length <= 80) penandatanganNama = it },
                            label = { Text("Nama Pejabat RT *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = penandatanganJabatan,
                            onValueChange = { if (it.length <= 100) penandatanganJabatan = it },
                            label = { Text("Jabatan Resmi RT *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (submissionMode == LetterSubmissionMode.PENGURUS) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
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
                                        text = "Persetujuan Ketua RT & Pengesahan QR",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Terbitkan kode SHA-256 & QR verifikasi dokumen secara langsung",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = approveAndSignNow,
                                    onCheckedChange = { approveAndSignNow = it },
                                    modifier = Modifier.testTag("letter_sign_switch")
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pengajuan online warga otomatis berstatus \"Menunggu Persetujuan\". Ketua RT akan memverifikasi syarat lalu menerbitkan QR pengesahan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (formError != null) {
                        Text(
                            text = formError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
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
                            if (nomorSurat.isBlank() ||
                                namaWarga.isBlank() ||
                                nik.isBlank() ||
                                alamat.isBlank() ||
                                keperluan.isBlank() ||
                                penandatanganNama.isBlank()
                            ) {
                                formError = "Nomor surat, nama warga, NIK, alamat, keperluan, dan penandatangan wajib diisi."
                                return@Button
                            }
                            val approvalStatus = when {
                                submissionMode == LetterSubmissionMode.ONLINE_WARGA && !isEdit ->
                                    LetterApprovalStatus.MENUNGGU
                                approveAndSignNow -> LetterApprovalStatus.DISETUJUI
                                initial != null -> initial.approvalStatusEnum()
                                else -> LetterApprovalStatus.MENUNGGU
                            }
                            val shouldSign = approvalStatus == LetterApprovalStatus.DISETUJUI && approveAndSignNow
                            val baseDraft = CoverLetter(
                                id = initial?.id ?: "",
                                userId = initial?.userId ?: "",
                                residentId = selectedResidentId,
                                nomorSurat = nomorSurat.trim(),
                                jenisSurat = selectedType.label,
                                nik = nik.trim(),
                                nomorKk = nomorKk.trim(),
                                namaWarga = namaWarga.trim(),
                                tempatTanggalLahir = tempatTanggalLahir.trim(),
                                jenisKelamin = jenisKelamin.trim(),
                                agama = agama.trim(),
                                statusPerkawinan = statusPerkawinan.trim(),
                                pekerjaan = pekerjaan.trim(),
                                alamat = alamat.trim(),
                                keperluan = keperluan.trim(),
                                isiSurat = isiSurat.trim(),
                                wilayahHeader = letterConfig.kopSummaryHeader(),
                                tanggalSurat = tanggalSurat.trim(),
                                modePengajuan = submissionMode.label,
                                statusPersetujuan = approvalStatus.label,
                                disetujuiOleh = if (approvalStatus == LetterApprovalStatus.DISETUJUI) {
                                    initial?.disetujuiOleh?.ifBlank { letterConfig.namaKetuaRt } ?: letterConfig.namaKetuaRt
                                } else {
                                    initial?.disetujuiOleh.orEmpty()
                                },
                                catatanKetuaRt = initial?.catatanKetuaRt.orEmpty(),
                                kewenanganPenandatangan = signerAuthority.label,
                                penandatanganNama = penandatanganNama.trim(),
                                penandatanganJabatan = penandatanganJabatan.trim().ifBlank { signerAuthority.defaultJabatan(letterConfig) },
                                lampiranNama = lampiranNama,
                                lampiranBase64 = lampiranBase64,
                                signedDigital = shouldSign,
                                signatureCode = if (shouldSign) initial?.signatureCode.orEmpty() else "",
                                qrPayload = if (shouldSign) initial?.qrPayload.orEmpty() else "",
                                signedAtMillis = if (shouldSign) initial?.signedAtMillis ?: 0L else 0L,
                                sampleData = false
                            )
                            val finalLetter = if (shouldSign && baseDraft.signatureCode.isBlank()) {
                                LetterSignatureHelper.createSignedSnapshot(baseDraft)
                            } else {
                                baseDraft
                            }
                            onSave(finalLetter)
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_letter_button")
                    ) {
                        Text(
                            when {
                                isEdit -> "Simpan Perubahan"
                                submissionMode == LetterSubmissionMode.ONLINE_WARGA -> "Kirim Pengajuan"
                                else -> "Terbitkan Surat"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LetterPreviewQrDialog(
    letter: CoverLetter,
    letterConfig: LetterTemplateConfig,
    onToggleSign: (Boolean) -> Unit,
    onRequestApproval: () -> Unit,
    onViewAttachment: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
    canApprove: Boolean = true
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val approval = letter.approvalStatusEnum()
    val isApprovedAndSigned = approval == LetterApprovalStatus.DISETUJUI &&
        letter.signedDigital &&
        letter.qrPayload.isNotBlank()

    val qrBitmap = remember(letter.qrPayload, isApprovedAndSigned) {
        if (isApprovedAndSigned) {
            QrAndPdfGenerator.generateQrBitmap(letter.qrPayload, 320)
        } else {
            null
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    QrAndPdfGenerator.writeCoverLetterPdf(out, letter, letterConfig)
                }
                onNotify("Dokumen PDF surat resmi tingkat RT berhasil disimpan.")
            } catch (e: Exception) {
                onNotify("Gagal menyimpan PDF surat: ${e.localizedMessage}")
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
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
                            text = "Pratinjau Dokumen, PDF & Cetak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${letter.nomorSurat} • ${approval.shortLabel}",
                            style = MonoNumberStyle,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Formal Paper Preview Sheet
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = buildString {
                                    appendLine(letterConfig.kopLine1())
                                    appendLine(letterConfig.kopLine2())
                                    if (letterConfig.kopLine3().isNotBlank()) append(letterConfig.kopLine3())
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HorizontalDivider(thickness = 1.5.dp, color = Color.Black)

                            Text(
                                text = letter.letterTypeEnum().label.uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Nomor: ${letter.nomorSurat}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = letter.effectiveBody(letterConfig),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black
                            )

                            LetterSheetField("Nama", letter.namaWarga)
                            LetterSheetField("NIK", letter.nik)
                            if (letter.nomorKk.isNotBlank()) LetterSheetField("No. KK", letter.nomorKk)
                            if (letter.tempatTanggalLahir.isNotBlank()) LetterSheetField("TTL", letter.tempatTanggalLahir)
                            LetterSheetField("Jenis Kelamin", letter.jenisKelamin)
                            if (letter.agama.isNotBlank()) LetterSheetField("Agama", letter.agama)
                            if (letter.pekerjaan.isNotBlank()) LetterSheetField("Pekerjaan", letter.pekerjaan)
                            LetterSheetField("Alamat", letter.alamat)
                            LetterSheetField("Keperluan", letter.keperluan)

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.widthIn(min = 185.dp)
                                ) {
                                    Text(
                                        text = "${letterConfig.kota.replace("Kota ", "").replace("Kabupaten ", "")}, ${letter.tanggalSurat}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = letter.penandatanganJabatan,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.Black,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Kewenangan: ${letter.signerAuthorityEnum().label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.DarkGray,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "QR Code Verifikasi ${letter.signatureCode}",
                                            modifier = Modifier
                                                .size(112.dp)
                                                .background(Color.White)
                                                .testTag("letter_qr_image")
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "TTD ELEKTRONIK TERVERIFIKASI",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF065F46)
                                        )
                                        Text(
                                            text = letter.signatureCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.DarkGray
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFF1F5F9),
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = when (approval) {
                                                    LetterApprovalStatus.MENUNGGU -> "Menunggu Persetujuan Ketua RT"
                                                    LetterApprovalStatus.DITOLAK -> "Pengajuan Ditolak Ketua RT"
                                                    LetterApprovalStatus.DISETUJUI -> "Belum Disahkan Digital QR"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.DarkGray,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = letter.penandatanganNama,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }

                            HorizontalDivider(color = Color.LightGray)
                            Text(
                                text = letterConfig.catatanKewenangan,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.DarkGray
                            )
                        }
                    }

                    if (letter.hasAttachment()) {
                        OutlinedButton(
                            onClick = onViewAttachment,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("preview_view_attachment_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lihat Dokumen Syarat: ${letter.lampiranNama.ifBlank { "Lampiran" }}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val safeFile = "Surat_${letter.letterTypeEnum().shortLabel}_${letter.namaWarga.replace(" ", "_")}.pdf"
                                pdfExportLauncher.launch(safeFile)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_letter_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Unduh PDF", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                QrAndPdfGenerator.printCoverLetter(context, letter, letterConfig)
                                    .onFailure { err ->
                                        onNotify("Gagal mencetak surat: ${err.localizedMessage}")
                                    }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_letter_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Cetak Surat", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shareCoverLetterText(context, letter, letterConfig, onNotify) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_letter_modal_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Bagikan", maxLines = 1)
                        }
                        if (canApprove) {
                            if (approval == LetterApprovalStatus.MENUNGGU) {
                                Button(
                                    onClick = onRequestApproval,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(48.dp)
                                        .testTag("modal_approve_letter_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Proses ACC Ketua RT", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onToggleSign(!letter.signedDigital) },
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(48.dp)
                                        .testTag("toggle_sign_modal_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        if (letter.signedDigital) "Cabut QR Sah" else "Sahkan QR",
                                        maxLines = 1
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
fun LetterTemplateConfigDialog(
    initial: LetterTemplateConfig,
    isBusy: Boolean,
    onSave: (LetterTemplateConfig) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)

    var rtLabel by remember(initial) { mutableStateOf(initial.rtLabel) }
    var rwLabel by remember(initial) { mutableStateOf(initial.rwLabel) }
    var kelurahan by remember(initial) { mutableStateOf(initial.kelurahan) }
    var kecamatan by remember(initial) { mutableStateOf(initial.kecamatan) }
    var kota by remember(initial) { mutableStateOf(initial.kota) }
    var provinsi by remember(initial) { mutableStateOf(initial.provinsi) }
    var kodeSuratWilayah by remember(initial) { mutableStateOf(initial.kodeSuratWilayah) }
    var namaKetuaRt by remember(initial) { mutableStateOf(initial.namaKetuaRt) }
    var namaSekretarisRt by remember(initial) { mutableStateOf(initial.namaSekretarisRt) }
    var namaWakilKetuaRt by remember(initial) { mutableStateOf(initial.namaWakilKetuaRt) }
    var catatanKewenangan by remember(initial) { mutableStateOf(initial.catatanKewenangan) }

    var editingType by remember { mutableStateOf(LetterType.KTP) }
    val templateDrafts = remember(initial) {
        mutableStateMapOf<String, String>().apply {
            LetterType.entries.forEach { type ->
                put(type.name, initial.resolveBodyTemplate(type))
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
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
                            text = "Pengaturan Kop Wilayah & Template Surat",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sesuaikan format surat dengan ketentuan pemerintah setempat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Identitas Wilayah Administratif Setempat",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = rtLabel,
                            onValueChange = { if (it.length <= 30) rtLabel = it },
                            label = { Text("RT *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rwLabel,
                            onValueChange = { if (it.length <= 30) rwLabel = it },
                            label = { Text("RW *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kodeSuratWilayah,
                            onValueChange = { if (it.length <= 30) kodeSuratWilayah = it },
                            label = { Text("Kode Nomor") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kelurahan,
                            onValueChange = { if (it.length <= 80) kelurahan = it },
                            label = { Text("Kelurahan / Desa *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kecamatan,
                            onValueChange = { if (it.length <= 80) kecamatan = it },
                            label = { Text("Kecamatan *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = kota,
                            onValueChange = { if (it.length <= 80) kota = it },
                            label = { Text("Kota / Kabupaten *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = provinsi,
                            onValueChange = { if (it.length <= 80) provinsi = it },
                            label = { Text("Provinsi") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Pejabat Penandatangan Sesuai Kewenangan RT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = namaKetuaRt,
                        onValueChange = { if (it.length <= 80) namaKetuaRt = it },
                        label = { Text("Nama Ketua RT *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = namaSekretarisRt,
                            onValueChange = { if (it.length <= 80) namaSekretarisRt = it },
                            label = { Text("Nama Sekretaris RT") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = namaWakilKetuaRt,
                            onValueChange = { if (it.length <= 80) namaWakilKetuaRt = it },
                            label = { Text("Nama Wakil Ketua RT") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = catatanKewenangan,
                        onValueChange = { if (it.length <= 500) catatanKewenangan = it },
                        label = { Text("Catatan Batasan Kewenangan (Footer Dokumen)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Edit Redaksi per Template Surat",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { templateDrafts[editingType.name] = editingType.defaultBodyTemplate }
                        ) {
                            Text("Reset Bawaan")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LetterType.entries.forEach { type ->
                            FilterChip(
                                selected = editingType == type,
                                onClick = { editingType = type },
                                label = { Text(type.shortLabel) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = templateDrafts[editingType.name] ?: editingType.defaultBodyTemplate,
                        onValueChange = { if (it.length <= 1600) templateDrafts[editingType.name] = it },
                        label = { Text("Isi Template: ${editingType.label}") },
                        supportingText = { Text("Variabel: {RT_RW}, {KELURAHAN}, {KECAMATAN}, {KOTA}, {NAMA}, {KEPERLUAN}") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_template_body_input")
                    )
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
                            onSave(
                                initial.copy(
                                    rtLabel = rtLabel.trim().ifBlank { "RT 02" },
                                    rwLabel = rwLabel.trim().ifBlank { "RW 08" },
                                    kelurahan = kelurahan.trim().ifBlank { "Kelurahan Pasir Kuda" },
                                    kecamatan = kecamatan.trim().ifBlank { "Kecamatan Bogor Barat" },
                                    kota = kota.trim().ifBlank { "Kota Bogor" },
                                    provinsi = provinsi.trim(),
                                    kodeSuratWilayah = kodeSuratWilayah.trim().ifBlank { "RT02-RW08" },
                                    namaKetuaRt = namaKetuaRt.trim().ifBlank { "Ketua RT" },
                                    namaSekretarisRt = namaSekretarisRt.trim(),
                                    namaWakilKetuaRt = namaWakilKetuaRt.trim(),
                                    catatanKewenangan = catatanKewenangan.trim()
                                        .ifBlank { LetterTemplateConfig.DEFAULT_AUTHORITY_DISCLAIMER },
                                    customTemplates = templateDrafts.toMap()
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_letter_config_button")
                    ) {
                        Text("Simpan Pengaturan")
                    }
                }
            }
        }
    }
}

@Composable
fun LetterApprovalDialog(
    letter: CoverLetter,
    ketuaRtName: String,
    isBusy: Boolean,
    onApprove: (catatan: String, autoSignQr: Boolean) -> Unit,
    onReject: (catatan: String) -> Unit,
    onViewAttachment: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)
    var catatan by remember(letter) { mutableStateOf(letter.catatanKetuaRt) }
    var autoSignQr by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Persetujuan Ketua RT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pejabat berwenang: $ketuaRtName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${letter.jenisSurat} • ${letter.nomorSurat}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pemohon: ${letter.namaWarga} (NIK ${letter.nik})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = letter.keperluan,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (letter.hasAttachment()) {
                    OutlinedButton(
                        onClick = onViewAttachment,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Periksa Dokumen Syarat (${letter.lampiranNama.ifBlank { "Foto" }})")
                    }
                } else {
                    Text(
                        text = "Catatan: Pemohon belum melampirkan foto dokumen persyaratan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                OutlinedTextField(
                    value = catatan,
                    onValueChange = { if (it.length <= 300) catatan = it },
                    label = { Text("Catatan Ketua RT (Opsional / Alasan Penolakan)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("approval_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sekaligus sahkan QR Verifikasi saat disetujui",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoSignQr,
                        onCheckedChange = { autoSignQr = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onReject(catatan) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_reject_letter_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Tolak")
                    }
                    Button(
                        onClick = { onApprove(catatan, autoSignQr) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("confirm_approve_letter_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Setujui Ketua RT")
                    }
                }
            }
        }
    }
}

@Composable
fun LetterAttachmentViewerDialog(
    letter: CoverLetter,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val bitmap = remember(letter.lampiranBase64) {
        FinanceMediaAndExportHelper.decodeBase64ToBitmap(letter.lampiranBase64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dokumen Persyaratan Warga",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${letter.namaWarga} • ${letter.lampiranNama.ifBlank { "Lampiran" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Foto persyaratan ${letter.lampiranNama}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Text(
                        text = "Foto dokumen persyaratan tidak tersedia atau tidak dapat dimuat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
fun QrSignatureVerifyDialog(
    letters: List<CoverLetter>,
    letterConfig: LetterTemplateConfig,
    onInspectLetter: (CoverLetter) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var codeInput by remember { mutableStateOf("") }
    val matchedLetter = remember(letters, codeInput) {
        LetterSignatureHelper.verifyLetter(letters, codeInput)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verifikasi QR Dokumen ${letterConfig.rtLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Periksa keaslian kode TTD digital atau isi hasil scan QR",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Kode Pengesahan / Nomor Surat / Payload QR") },
                    placeholder = { Text("Misal: RT02-... atau 001/${letterConfig.kodeSuratWilayah}/XI/2026") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_verify_input")
                )

                if (codeInput.isNotBlank()) {
                    if (matchedLetter != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_verify_valid_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "DOKUMEN SAH & TERVERIFIKASI",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = "${matchedLetter.jenisSurat} • ${matchedLetter.nomorSurat}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Pemohon: ${matchedLetter.namaWarga} (NIK ${matchedLetter.nik})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Kewenangan: ${matchedLetter.penandatanganNama} (${matchedLetter.signerAuthorityEnum().label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { onInspectLetter(matchedLetter) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Lihat Pratinjau, PDF & Cetak")
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_verify_invalid_card")
                        ) {
                            Text(
                                text = "Kode atau nomor surat tidak ditemukan di arsip pengesahan digital ${letterConfig.rtLabel} ${letterConfig.rwLabel}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterSheetField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.DarkGray,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.bodySmall,
            color = Color.DarkGray
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            modifier = Modifier.weight(1f)
        )
    }
}
