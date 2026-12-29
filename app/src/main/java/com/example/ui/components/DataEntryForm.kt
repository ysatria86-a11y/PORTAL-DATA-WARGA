package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.KlasifikasiKategori
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.WargaOptions
import com.example.data.validation.IdentityValidator
import com.example.ui.theme.MonoNumberStyle

enum class EntryFormMode(val label: String) {
    HOUSEHOLD("Kartu Keluarga (KK)"),
    CITIZEN("Data Warga")
}

/**
 * Reusable Data Entry Form Dialog for creating/editing KK and Citizen records in Firestore
 * with strict 16-digit NIK & Nomor KK validation and duplicate protection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataEntryFormDialog(
    initialMode: EntryFormMode = EntryFormMode.HOUSEHOLD,
    allowModeSwitch: Boolean = true,
    initialHousehold: Household? = null,
    initialResident: Resident? = null,
    preselectedKk: Household? = null,
    existingHouseholds: List<Household> = emptyList(),
    existingResidents: List<Resident> = emptyList(),
    isBusy: Boolean = false,
    onSaveHousehold: (Household) -> Unit,
    onSaveResident: (Resident) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 620.dp)
                .heightIn(max = 800.dp),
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
                            text = when {
                                mode == EntryFormMode.HOUSEHOLD && initialHousehold != null -> "Edit Kartu Keluarga (KK)"
                                mode == EntryFormMode.HOUSEHOLD -> "Entri Kartu Keluarga Baru"
                                initialResident != null -> "Edit Biodata Warga"
                                else -> "Entri Warga Baru"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "RT 02 RW 08 Kel. Pasir Kuda • Tersimpan ke Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup formulir")
                    }
                }

                if (allowModeSwitch && initialHousehold == null && initialResident == null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry_mode_switcher")
                    ) {
                        EntryFormMode.entries.forEachIndexed { index, entryMode ->
                            SegmentedButton(
                                selected = mode == entryMode,
                                onClick = { mode = entryMode },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = EntryFormMode.entries.size
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (entryMode == EntryFormMode.HOUSEHOLD) {
                                            Icons.Filled.AddHome
                                        } else {
                                            Icons.Filled.PersonAdd
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            ) {
                                Text(entryMode.label)
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                if (mode == EntryFormMode.HOUSEHOLD) {
                    HouseholdEntryForm(
                        initial = initialHousehold,
                        existingHouseholds = existingHouseholds,
                        isBusy = isBusy,
                        onSave = onSaveHousehold,
                        onCancel = onDismiss
                    )
                } else {
                    CitizenEntryForm(
                        initial = initialResident,
                        preselectedKk = preselectedKk,
                        existingHouseholds = existingHouseholds,
                        existingResidents = existingResidents,
                        isBusy = isBusy,
                        onSave = onSaveResident,
                        onCancel = onDismiss
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseholdEntryForm(
    initial: Household?,
    existingHouseholds: List<Household>,
    isBusy: Boolean,
    onSave: (Household) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nomorKk by remember(initial) { mutableStateOf(initial?.nomorKk.orEmpty()) }
    var kepalaKeluarga by remember(initial) { mutableStateOf(initial?.kepalaKeluarga.orEmpty()) }
    var nomorRumah by remember(initial) { mutableStateOf(initial?.nomorRumah.orEmpty()) }
    var alamat by remember(initial) { mutableStateOf(initial?.alamat ?: "Jl. Pasir Kuda, RT 02 RW 08") }
    var statusRumah by remember(initial) { mutableStateOf(initial?.statusRumahEnum() ?: StatusRumah.MILIK_SENDIRI) }
    var submitted by remember { mutableStateOf(false) }

    val kkValidation = remember(nomorKk, existingHouseholds, initial?.id) {
        IdentityValidator.validateNomorKk(nomorKk, existingHouseholds, initial?.id)
    }
    val kepalaValidation = remember(kepalaKeluarga) {
        IdentityValidator.validateRequiredText(kepalaKeluarga, "Nama Kepala Keluarga", 120)
    }
    val rumahValidation = remember(nomorRumah) {
        IdentityValidator.validateRequiredText(nomorRumah, "Nomor Rumah", 40)
    }

    val showKkError = (submitted || nomorKk.isNotEmpty()) && !kkValidation.isValid
    val showKepalaError = submitted && !kepalaValidation.isValid
    val showRumahError = submitted && !rumahValidation.isValid

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrivacyFormStrip()

            OutlinedTextField(
                value = nomorKk,
                onValueChange = { nomorKk = IdentityValidator.normalizeDigits(it) },
                label = { Text("Nomor KK (16 digit) *") },
                placeholder = { Text("327104xxxxxxxxxx") },
                textStyle = MonoNumberStyle,
                isError = showKkError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showKkError) kkValidation.errorMessage.orEmpty()
                            else if (kkValidation.isValid) "Format 16 digit valid"
                            else "Masukkan 16 digit angka sesuai Kartu Keluarga"
                        )
                        Text(
                            text = "${nomorKk.length}/16",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                trailingIcon = {
                    if (kkValidation.isValid) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Nomor KK valid",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_nomor_kk")
            )

            OutlinedTextField(
                value = kepalaKeluarga,
                onValueChange = { kepalaKeluarga = it.take(120) },
                label = { Text("Nama Kepala Keluarga *") },
                isError = showKepalaError,
                supportingText = if (showKepalaError) {
                    { Text(kepalaValidation.errorMessage.orEmpty()) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_kepala_keluarga")
            )

            OutlinedTextField(
                value = nomorRumah,
                onValueChange = { nomorRumah = it.take(40) },
                label = { Text("Nomor / Blok Rumah *") },
                placeholder = { Text("Contoh: 12A atau B-05") },
                isError = showRumahError,
                supportingText = if (showRumahError) {
                    { Text(rumahValidation.errorMessage.orEmpty()) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_nomor_rumah")
            )

            OutlinedTextField(
                value = alamat,
                onValueChange = { alamat = it.take(250) },
                label = { Text("Alamat Lengkap") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_alamat_kk")
            )

            Text(
                text = "Status Hunian Rumah",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusRumah.entries.forEach { option ->
                    FilterChip(
                        selected = statusRumah == option,
                        onClick = { statusRumah = option },
                        label = { Text(option.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Batal")
            }
            Button(
                onClick = {
                    submitted = true
                    if (kkValidation.isValid && kepalaValidation.isValid && rumahValidation.isValid) {
                        onSave(
                            (initial ?: Household()).copy(
                                nomorKk = nomorKk.trim(),
                                kepalaKeluarga = kepalaKeluarga.trim(),
                                nomorRumah = nomorRumah.trim(),
                                alamat = alamat.trim(),
                                statusRumah = statusRumah.label,
                                sampleData = false
                            )
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_kk_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan KK")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CitizenEntryForm(
    initial: Resident?,
    preselectedKk: Household?,
    existingHouseholds: List<Household>,
    existingResidents: List<Resident>,
    isBusy: Boolean,
    onSave: (Resident) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialKk = preselectedKk
        ?: existingHouseholds.firstOrNull { it.id == initial?.kkId || it.nomorKk == initial?.nomorKk }

    var selectedKkId by remember(initial, preselectedKk) { mutableStateOf(initialKk?.id ?: initial?.kkId.orEmpty()) }
    var nomorKk by remember(initial, preselectedKk) { mutableStateOf(initialKk?.nomorKk ?: initial?.nomorKk.orEmpty()) }
    var nomorRumah by remember(initial, preselectedKk) { mutableStateOf(initialKk?.nomorRumah ?: initial?.nomorRumah.orEmpty()) }
    var nik by remember(initial) { mutableStateOf(initial?.nik.orEmpty()) }
    var namaLengkap by remember(initial) { mutableStateOf(initial?.namaLengkap.orEmpty()) }
    var tempatLahir by remember(initial) { mutableStateOf(initial?.tempatLahir.orEmpty()) }
    var tanggalLahir by remember(initial) { mutableStateOf(initial?.tanggalLahir.orEmpty()) }
    var jenisKelamin by remember(initial) { mutableStateOf(initial?.jenisKelaminEnum() ?: JenisKelamin.LAKI_LAKI) }
    var agama by remember(initial) { mutableStateOf(initial?.agama ?: "Islam") }
    var statusPerkawinan by remember(initial) { mutableStateOf(initial?.statusPerkawinan ?: "Belum Kawin") }
    var pekerjaan by remember(initial) { mutableStateOf(initial?.pekerjaan.orEmpty()) }
    var statusDalamKeluarga by remember(initial) { mutableStateOf(initial?.statusDalamKeluarga ?: "Kepala Keluarga") }
    var statusTinggal by remember(initial) { mutableStateOf(initial?.statusTinggalEnum() ?: StatusTinggal.TETAP) }
    var lansia by remember(initial) { mutableStateOf(initial?.lansia ?: false) }
    var balitaPosyandu by remember(initial) { mutableStateOf(initial?.balitaPosyandu ?: false) }
    var disabilitas by remember(initial) { mutableStateOf(initial?.disabilitas ?: false) }
    var penerimaBansos by remember(initial) { mutableStateOf(initial?.penerimaBansos ?: false) }
    var jenisBansos by remember(initial) { mutableStateOf(initial?.jenisBansos.orEmpty()) }
    var catatanKhusus by remember(initial) { mutableStateOf(initial?.catatanKhusus.orEmpty()) }

    var kkMenuExpanded by remember { mutableStateOf(false) }
    var agamaMenuExpanded by remember { mutableStateOf(false) }
    var kawinMenuExpanded by remember { mutableStateOf(false) }
    var hubMenuExpanded by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val nikValidation = remember(nik, existingResidents, initial?.id) {
        IdentityValidator.validateNik(nik, existingResidents, initial?.id)
    }
    val kkValidation = remember(nomorKk) {
        IdentityValidator.validateCitizenNomorKk(nomorKk)
    }
    val namaValidation = remember(namaLengkap) {
        IdentityValidator.validateRequiredText(namaLengkap, "Nama Lengkap", 120)
    }
    val tanggalValidation = remember(tanggalLahir) {
        IdentityValidator.validateOptionalDate(tanggalLahir)
    }

    val showNikError = (submitted || nik.isNotEmpty()) && !nikValidation.isValid
    val showKkError = (submitted || nomorKk.isNotEmpty()) && !kkValidation.isValid
    val showNamaError = submitted && !namaValidation.isValid
    val showDateError = (submitted || tanggalLahir.isNotEmpty()) && !tanggalValidation.isValid

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrivacyFormStrip()

            if (existingHouseholds.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = kkMenuExpanded,
                    onExpandedChange = { kkMenuExpanded = !kkMenuExpanded }
                ) {
                    val selectedLabel = existingHouseholds.firstOrNull { it.id == selectedKkId }
                        ?.let { "${it.kepalaKeluarga} (Rumah ${it.nomorRumah} • ${it.nomorKk})" }
                        ?: if (nomorKk.isNotBlank()) "No. KK: $nomorKk" else "Pilih Kartu Keluarga (KK)"
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kartu Keluarga (KK) Terkait") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kkMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = kkMenuExpanded,
                        onDismissRequest = { kkMenuExpanded = false }
                    ) {
                        existingHouseholds.forEach { kk ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(kk.kepalaKeluarga, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "No. KK ${kk.nomorKk} • Rumah ${kk.nomorRumah}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                },
                                onClick = {
                                    selectedKkId = kk.id
                                    nomorKk = kk.nomorKk
                                    nomorRumah = kk.nomorRumah
                                    kkMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nomorKk,
                onValueChange = {
                    nomorKk = IdentityValidator.normalizeDigits(it)
                    val matched = existingHouseholds.firstOrNull { kk -> kk.nomorKk == nomorKk }
                    selectedKkId = matched?.id.orEmpty()
                    if (matched != null && nomorRumah.isBlank()) {
                        nomorRumah = matched.nomorRumah
                    }
                },
                label = { Text("Nomor KK (16 digit) *") },
                placeholder = { Text("327104xxxxxxxxxx") },
                textStyle = MonoNumberStyle,
                isError = showKkError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showKkError) kkValidation.errorMessage.orEmpty()
                            else if (kkValidation.isValid) "Format Nomor KK 16 digit valid"
                            else "Wajib 16 digit sesuai Kartu Keluarga"
                        )
                        Text("${nomorKk.length}/16", fontWeight = FontWeight.SemiBold)
                    }
                },
                trailingIcon = {
                    if (kkValidation.isValid) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Nomor KK valid",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_warga_nomor_kk")
            )

            OutlinedTextField(
                value = nomorRumah,
                onValueChange = { nomorRumah = it.take(40) },
                label = { Text("Nomor / Blok Rumah") },
                placeholder = { Text("Contoh: 12A atau B-05") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = nik,
                onValueChange = { nik = IdentityValidator.normalizeDigits(it) },
                label = { Text("NIK (16 digit) *") },
                placeholder = { Text("327104xxxxxxxxxx") },
                textStyle = MonoNumberStyle,
                isError = showNikError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showNikError) nikValidation.errorMessage.orEmpty()
                            else if (nikValidation.isValid) "Format NIK 16 digit valid"
                            else "Masukkan 16 digit angka sesuai KTP/KK"
                        )
                        Text("${nik.length}/16", fontWeight = FontWeight.SemiBold)
                    }
                },
                trailingIcon = {
                    if (nikValidation.isValid) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "NIK valid",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_nik")
            )

            OutlinedTextField(
                value = namaLengkap,
                onValueChange = { namaLengkap = it.take(120) },
                label = { Text("Nama Lengkap *") },
                isError = showNamaError,
                supportingText = if (showNamaError) {
                    { Text(namaValidation.errorMessage.orEmpty()) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_nama_warga")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = tempatLahir,
                    onValueChange = { tempatLahir = it.take(80) },
                    label = { Text("Tempat Lahir") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tanggalLahir,
                    onValueChange = { tanggalLahir = it.take(10) },
                    label = { Text("Tgl Lahir") },
                    placeholder = { Text("DD-MM-YYYY") },
                    isError = showDateError,
                    supportingText = if (showDateError) {
                        { Text(tanggalValidation.errorMessage.orEmpty()) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Jenis Kelamin", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JenisKelamin.entries.forEach { jk ->
                    FilterChip(
                        selected = jenisKelamin == jk,
                        onClick = { jenisKelamin = jk },
                        label = { Text(jk.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = agamaMenuExpanded,
                    onExpandedChange = { agamaMenuExpanded = !agamaMenuExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = agama,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Agama") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(agamaMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = agamaMenuExpanded,
                        onDismissRequest = { agamaMenuExpanded = false }
                    ) {
                        WargaOptions.agamaList.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    agama = item
                                    agamaMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = kawinMenuExpanded,
                    onExpandedChange = { kawinMenuExpanded = !kawinMenuExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = statusPerkawinan,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status Kawin") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(kawinMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = kawinMenuExpanded,
                        onDismissRequest = { kawinMenuExpanded = false }
                    ) {
                        WargaOptions.perkawinanList.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    statusPerkawinan = item
                                    kawinMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = pekerjaan,
                onValueChange = { pekerjaan = it.take(80) },
                label = { Text("Pekerjaan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = hubMenuExpanded,
                onExpandedChange = { hubMenuExpanded = !hubMenuExpanded }
            ) {
                OutlinedTextField(
                    value = statusDalamKeluarga,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Status dalam Keluarga") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(hubMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = hubMenuExpanded,
                    onDismissRequest = { hubMenuExpanded = false }
                ) {
                    WargaOptions.hubunganKeluargaList.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                statusDalamKeluarga = item
                                hubMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Text("Status Tinggal di RT 02", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusTinggal.entries.forEach { st ->
                    FilterChip(
                        selected = statusTinggal == st,
                        onClick = { statusTinggal = st },
                        label = { Text(st.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Klasifikasi Khusus, Posyandu & Bansos", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = lansia,
                    onClick = { lansia = !lansia },
                    label = { Text(KlasifikasiKategori.LANSIA.shortLabel) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = balitaPosyandu,
                    onClick = { balitaPosyandu = !balitaPosyandu },
                    label = { Text(KlasifikasiKategori.BALITA_POSYANDU.shortLabel) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = disabilitas,
                    onClick = { disabilitas = !disabilitas },
                    label = { Text(KlasifikasiKategori.DISABILITAS.shortLabel) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = penerimaBansos,
                    onClick = {
                        penerimaBansos = !penerimaBansos
                        if (penerimaBansos && jenisBansos.isBlank()) {
                            jenisBansos = WargaOptions.jenisBansosList.first()
                        }
                    },
                    label = { Text(KlasifikasiKategori.PENERIMA_BANSOS.label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            if (penerimaBansos) {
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
                    label = { Text("Jenis / Program Bansos") },
                    placeholder = { Text("Contoh: PKH, BPNT, BLT, atau KIS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_jenis_bansos")
                )
            }

            OutlinedTextField(
                value = catatanKhusus,
                onValueChange = { catatanKhusus = it.take(200) },
                label = { Text("Catatan Khusus / Posyandu (Opsional)") },
                placeholder = { Text("Contoh: Kader Posyandu Melati / butuh kursi roda") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_catatan_khusus")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Batal")
            }
            Button(
                onClick = {
                    submitted = true
                    if (
                        nikValidation.isValid &&
                        kkValidation.isValid &&
                        namaValidation.isValid &&
                        tanggalValidation.isValid
                    ) {
                        onSave(
                            (initial ?: Resident()).copy(
                                kkId = selectedKkId,
                                nomorKk = nomorKk.trim(),
                                nomorRumah = nomorRumah.trim(),
                                nik = nik.trim(),
                                namaLengkap = namaLengkap.trim(),
                                tempatLahir = tempatLahir.trim(),
                                tanggalLahir = tanggalLahir.trim(),
                                jenisKelamin = jenisKelamin.label,
                                agama = agama,
                                statusPerkawinan = statusPerkawinan,
                                pekerjaan = pekerjaan.trim(),
                                statusDalamKeluarga = statusDalamKeluarga,
                                statusTinggal = statusTinggal.label,
                                lansia = lansia,
                                balitaPosyandu = balitaPosyandu,
                                disabilitas = disabilitas,
                                penerimaBansos = penerimaBansos,
                                jenisBansos = if (penerimaBansos) jenisBansos.trim() else "",
                                catatanKhusus = catatanKhusus.trim(),
                                sampleData = false
                            )
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_warga_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan Warga")
            }
        }
    }
}

@Composable
private fun PrivacyFormStrip() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "NIK & Nomor KK bersifat rahasia (UU PDP). Pastikan 16 digit sesuai dokumen resmi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}
