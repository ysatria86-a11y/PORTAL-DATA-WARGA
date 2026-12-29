package com.example.data.backup

import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.CashCategory
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.CoverLetter
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinanceReportHelper
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSignatureHelper
import com.example.data.model.LetterSignerAuthority
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.TreasurerVerifyStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BackupRestoreMode(val label: String, val description: String) {
    MERGE_UPSERT(
        label = "Gabung & Perbarui (Aman)",
        description = "Memperbarui dokumen dengan ID yang sama dan menambahkan data dari cadangan tanpa menghapus data baru yang sudah ada."
    ),
    REPLACE_ALL(
        label = "Ganti Penuh (Hapus & Timpa)",
        description = "Menghapus seluruh data saat ini di Firestore lalu memulihkan persis sesuai isi file cadangan JSON."
    )
}

data class FirestoreBackupPackage(
    val schema: String = FirestoreBackupHelper.BACKUP_SCHEMA,
    val version: Int = FirestoreBackupHelper.BACKUP_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val exportedAtIso: String = FirestoreBackupHelper.formatIsoUtc(exportedAtMillis),
    val wilayahLabel: String = "RT 02 RW 08 Kel. Pasir Kuda",
    val households: List<Household> = emptyList(),
    val residents: List<Resident> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val letters: List<CoverLetter> = emptyList(),
    val dues: List<DuesRecord> = emptyList(),
    val cashTransactions: List<CashTransaction> = emptyList(),
    val duesConfig: DuesConfig? = null,
    val letterConfig: LetterTemplateConfig? = null
) {
    val totalDocuments: Int
        get() = households.size +
            residents.size +
            announcements.size +
            letters.size +
            dues.size +
            cashTransactions.size

    val configCount: Int
        get() = (if (duesConfig != null) 1 else 0) + (if (letterConfig != null) 1 else 0)
}

data class RestoreSummary(
    val householdsCount: Int,
    val residentsCount: Int,
    val announcementsCount: Int,
    val lettersCount: Int,
    val duesCount: Int,
    val cashTransactionsCount: Int,
    val restoredConfigs: Int,
    val deletedCount: Int
) {
    val totalRestoredDocs: Int
        get() = householdsCount +
            residentsCount +
            announcementsCount +
            lettersCount +
            duesCount +
            cashTransactionsCount
}

object FirestoreBackupHelper {
    const val BACKUP_SCHEMA = "warga-rt02-firestore-backup"
    const val BACKUP_VERSION = 1

    private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val INVALID_ID_CHARS_REGEX = Regex("[^a-zA-Z0-9_\\-]")
    private val BULAN_TAHUN_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")

    fun formatIsoUtc(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }

    fun formatReadableTimestamp(millis: Long): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    fun suggestedBackupFileName(millis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(millis))
        return "backup_firestore_rt02_$stamp.json"
    }

    fun sanitizeFirestoreDocId(
        rawId: String,
        prefix: String,
        index: Int,
        usedIds: MutableSet<String>
    ): String {
        val trimmed = rawId.trim()
        val candidateBase = if (VALID_DOC_ID_REGEX.matches(trimmed)) {
            trimmed
        } else {
            val cleaned = trimmed.replace(INVALID_ID_CHARS_REGEX, "_").trim('_').take(110)
            if (cleaned.isNotEmpty()) cleaned else "${prefix}_${index + 1}"
        }
        var candidate = candidateBase.take(128)
        var suffix = 1
        while (candidate in usedIds || !VALID_DOC_ID_REGEX.matches(candidate)) {
            val suffixText = "_$suffix"
            candidate = candidateBase.take(128 - suffixText.length) + suffixText
            suffix++
        }
        usedIds.add(candidate)
        return candidate
    }

    fun sanitizePackageForRestore(pkg: FirestoreBackupPackage): FirestoreBackupPackage {
        val kkIdsUsed = mutableSetOf<String>()
        val kkIdMap = mutableMapOf<String, String>()
        val sanitizedHouseholds = pkg.households.mapIndexed { idx, raw ->
            val oldId = raw.id.trim()
            val newId = sanitizeFirestoreDocId(oldId, "kk", idx, kkIdsUsed)
            if (oldId.isNotEmpty()) kkIdMap[oldId] = newId
            raw.copy(
                id = newId,
                nomorKk = raw.nomorKk.trim().ifBlank { "0000000000000000" }.take(30),
                kepalaKeluarga = raw.kepalaKeluarga.trim().ifBlank { "Kepala Keluarga" }.take(120),
                alamat = raw.alamat.trim().take(250),
                nomorRumah = raw.nomorRumah.trim().ifBlank { "-" }.take(40),
                statusRumah = StatusRumah.fromLabel(raw.statusRumah).label
            )
        }

        val resIdsUsed = mutableSetOf<String>()
        val resIdMap = mutableMapOf<String, String>()
        val sanitizedResidents = pkg.residents.mapIndexed { idx, raw ->
            val oldId = raw.id.trim()
            val newId = sanitizeFirestoreDocId(oldId, "warga", idx, resIdsUsed)
            if (oldId.isNotEmpty()) resIdMap[oldId] = newId
            val mappedKkId = kkIdMap[raw.kkId.trim()] ?: raw.kkId.trim()
            raw.copy(
                id = newId,
                kkId = mappedKkId.take(128),
                nomorKk = raw.nomorKk.trim().ifBlank { "0000000000000000" }.take(30),
                nomorRumah = raw.nomorRumah.trim().take(40),
                nik = raw.nik.trim().ifBlank { "0000000000000000" }.take(30),
                namaLengkap = raw.namaLengkap.trim().ifBlank { "Warga RT 02" }.take(120),
                tempatLahir = raw.tempatLahir.trim().take(80),
                tanggalLahir = raw.tanggalLahir.trim().take(30),
                jenisKelamin = JenisKelamin.fromLabel(raw.jenisKelamin).label,
                agama = raw.agama.trim().ifBlank { "Islam" }.take(40),
                statusPerkawinan = raw.statusPerkawinan.trim().ifBlank { "Belum Kawin" }.take(40),
                pekerjaan = raw.pekerjaan.trim().take(80),
                statusDalamKeluarga = raw.statusDalamKeluarga.trim().ifBlank { "Anggota Keluarga" }.take(50),
                statusTinggal = StatusTinggal.fromLabel(raw.statusTinggal).label,
                jenisBansos = if (raw.penerimaBansos) raw.jenisBansos.trim().take(60) else "",
                catatanKhusus = raw.catatanKhusus.trim().take(200)
            )
        }

        val annIdsUsed = mutableSetOf<String>()
        val sanitizedAnnouncements = pkg.announcements.mapIndexed { idx, raw ->
            val newId = sanitizeFirestoreDocId(raw.id, "info", idx, annIdsUsed)
            raw.copy(
                id = newId,
                judul = raw.judul.trim().ifBlank { "Pengumuman RT" }.take(120),
                isi = raw.isi.trim().ifBlank { "-" }.take(600),
                kategori = AnnouncementCategory.fromLabel(raw.kategori).label,
                tanggalAgenda = raw.tanggalAgenda.trim().take(40),
                waktuAgenda = raw.waktuAgenda.trim().take(30),
                lokasi = raw.lokasi.trim().take(120),
                penanggungJawab = raw.penanggungJawab.trim().take(80)
            )
        }

        val letterIdsUsed = mutableSetOf<String>()
        val sanitizedLetters = pkg.letters.mapIndexed { idx, raw ->
            val newId = sanitizeFirestoreDocId(raw.id, "surat", idx, letterIdsUsed)
            val mappedResidentId = resIdMap[raw.residentId.trim()] ?: raw.residentId.trim()
            val approval = LetterApprovalStatus.fromLabel(raw.statusPersetujuan)
            val baseLetter = raw.copy(
                id = newId,
                residentId = mappedResidentId.take(128),
                nomorSurat = raw.nomorSurat.trim().ifBlank { "001/RT02-RW08/I/2026" }.take(60),
                jenisSurat = LetterType.fromLabel(raw.jenisSurat).label,
                nik = raw.nik.trim().ifBlank { "0000000000000000" }.take(20),
                nomorKk = raw.nomorKk.trim().take(20),
                namaWarga = raw.namaWarga.trim().ifBlank { "Warga RT 02" }.take(120),
                tempatTanggalLahir = raw.tempatTanggalLahir.trim().take(120),
                jenisKelamin = JenisKelamin.fromLabel(raw.jenisKelamin).label,
                agama = raw.agama.trim().take(40),
                statusPerkawinan = raw.statusPerkawinan.trim().take(40),
                pekerjaan = raw.pekerjaan.trim().take(80),
                alamat = raw.alamat.trim().ifBlank { "RT 02 RW 08 Kel. Pasir Kuda" }.take(240),
                keperluan = raw.keperluan.trim().ifBlank { "Administrasi lingkungan RT" }.take(400),
                isiSurat = raw.isiSurat.trim().take(1600),
                wilayahHeader = raw.wilayahHeader.trim().take(300),
                tanggalSurat = raw.tanggalSurat.trim().ifBlank { LetterSignatureHelper.formatIndonesianDate() }.take(40),
                modePengajuan = LetterSubmissionMode.fromLabel(raw.modePengajuan).label,
                statusPersetujuan = approval.label,
                disetujuiOleh = raw.disetujuiOleh.trim().take(80),
                catatanKetuaRt = raw.catatanKetuaRt.trim().take(300),
                kewenanganPenandatangan = LetterSignerAuthority.fromLabel(raw.kewenanganPenandatangan).label,
                penandatanganNama = raw.penandatanganNama.trim().ifBlank { "Ketua RT 02" }.take(80),
                penandatanganJabatan = raw.penandatanganJabatan.trim().ifBlank { "Ketua RT 02 RW 08" }.take(100),
                lampiranNama = raw.lampiranNama.trim().take(120),
                lampiranBase64 = raw.lampiranBase64.take(195_000)
            )
            if (approval != LetterApprovalStatus.DISETUJUI || !baseLetter.signedDigital) {
                baseLetter.copy(
                    signedDigital = false,
                    signatureCode = "",
                    qrPayload = "",
                    signedAtMillis = 0L
                )
            } else if (baseLetter.signatureCode.isBlank()) {
                LetterSignatureHelper.createSignedSnapshot(baseLetter)
            } else {
                baseLetter.copy(
                    signatureCode = baseLetter.signatureCode.trim().take(80),
                    qrPayload = baseLetter.qrPayload.trim().take(500),
                    signedAtMillis = baseLetter.signedAtMillis.coerceAtLeast(0L)
                )
            }
        }

        val duesIdsUsed = mutableSetOf<String>()
        val duesIdMap = mutableMapOf<String, String>()
        val sanitizedDues = pkg.dues.mapIndexed { idx, raw ->
            val oldId = raw.id.trim()
            val newId = sanitizeFirestoreDocId(oldId, "dues", idx, duesIdsUsed)
            if (oldId.isNotEmpty()) duesIdMap[oldId] = newId
            val mappedKkId = kkIdMap[raw.householdId.trim()] ?: raw.householdId.trim()
            val safeNominal = raw.nominal.coerceIn(0L, 100_000_000L)
            val safePaid = raw.nominalDibayar.coerceIn(0L, 100_000_000L)
            val safeBulan = raw.bulanTahun.trim().takeIf { BULAN_TAHUN_REGEX.matches(it) }
                ?: FinanceReportHelper.currentBulanTahun()
            raw.copy(
                id = newId,
                householdId = mappedKkId.take(128),
                nomorKk = raw.nomorKk.trim().ifBlank { "0000000000000000" }.take(30),
                kepalaKeluarga = raw.kepalaKeluarga.trim().ifBlank { "Kepala Keluarga" }.take(120),
                nomorRumah = raw.nomorRumah.trim().take(40),
                bulanTahun = safeBulan,
                jenisIuran = DuesType.fromLabel(raw.jenisIuran).label,
                nominal = safeNominal,
                nominalDibayar = safePaid,
                statusBayar = DuesRecord.resolveStatus(safeNominal, safePaid, DuesPaymentStatus.fromLabel(raw.statusBayar)).label,
                tanggalBayar = raw.tanggalBayar.trim().take(30),
                metodeBayar = raw.metodeBayar.trim().take(40),
                verifikasiBendahara = TreasurerVerifyStatus.fromLabel(raw.verifikasiBendahara).label,
                verifiedBy = raw.verifiedBy.trim().take(80),
                buktiTransferNama = raw.buktiTransferNama.trim().take(120),
                buktiTransferBase64 = raw.buktiTransferBase64.take(200_000),
                catatan = raw.catatan.trim().take(200)
            )
        }

        val cashIdsUsed = mutableSetOf<String>()
        val sanitizedCash = pkg.cashTransactions.mapIndexed { idx, raw ->
            val newId = sanitizeFirestoreDocId(raw.id, "kas", idx, cashIdsUsed)
            val mappedKkId = kkIdMap[raw.terkaitKkId.trim()] ?: raw.terkaitKkId.trim()
            val mappedDuesId = duesIdMap[raw.terkaitDuesId.trim()] ?: raw.terkaitDuesId.trim()
            val tipeEnum = CashFlowType.fromLabel(raw.tipe)
            val tanggal = raw.tanggalTransaksi.trim().ifBlank { FinanceReportHelper.currentTanggalDdMmYyyy() }.take(30)
            val safeBulan = FinanceReportHelper.extractBulanTahunFromDate(tanggal)
                .takeIf { BULAN_TAHUN_REGEX.matches(it) }
                ?: raw.bulanTahun.trim().takeIf { BULAN_TAHUN_REGEX.matches(it) }
                ?: FinanceReportHelper.currentBulanTahun()
            raw.copy(
                id = newId,
                tipe = tipeEnum.label,
                kategori = CashCategory.fromLabel(raw.kategori, tipeEnum).label,
                judul = raw.judul.trim().ifBlank { "Transaksi Kas RT" }.take(120),
                deskripsi = raw.deskripsi.trim().take(400),
                nominal = raw.nominal.coerceIn(1L, 500_000_000L),
                tanggalTransaksi = tanggal,
                bulanTahun = safeBulan,
                picNama = raw.picNama.trim().take(80),
                terkaitKkId = mappedKkId.take(128),
                terkaitDuesId = mappedDuesId.take(128),
                statusPersetujuan = ExpenseApprovalStatus.fromLabel(raw.statusPersetujuan).label,
                disetujuiOleh = raw.disetujuiOleh.trim().take(80),
                buktiFotoNama = raw.buktiFotoNama.trim().take(120),
                buktiFotoBase64 = raw.buktiFotoBase64.take(200_000)
            )
        }

        val sanitizedDuesConfig = pkg.duesConfig?.let { cfg ->
            cfg.copy(
                id = "config",
                tarifBulanan = cfg.tarifBulanan.coerceIn(0L, 50_000_000L),
                tarifKeamanan = cfg.tarifKeamanan.coerceIn(0L, 50_000_000L),
                tarifKebersihan = cfg.tarifKebersihan.coerceIn(0L, 50_000_000L),
                tarifSosial = cfg.tarifSosial.coerceIn(0L, 50_000_000L),
                tarifKegiatan = cfg.tarifKegiatan.coerceIn(0L, 50_000_000L),
                jatuhTempoHari = cfg.jatuhTempoHari.coerceIn(1, 28),
                namaBankRekening = cfg.namaBankRekening.trim().take(120),
                qrisPayloadOrLink = cfg.qrisPayloadOrLink.trim().take(500),
                namaBendahara = cfg.namaBendahara.trim().ifBlank { "Bendahara RT 02" }.take(80),
                namaKetuaRt = cfg.namaKetuaRt.trim().ifBlank { "Ketua RT 02 RW 08" }.take(80)
            )
        }

        val sanitizedLetterConfig = pkg.letterConfig?.let { cfg ->
            cfg.copy(
                id = "config",
                rtLabel = cfg.rtLabel.trim().ifBlank { "RT 02" }.take(30),
                rwLabel = cfg.rwLabel.trim().ifBlank { "RW 08" }.take(30),
                kelurahan = cfg.kelurahan.trim().ifBlank { "Kelurahan Pasir Kuda" }.take(80),
                kecamatan = cfg.kecamatan.trim().ifBlank { "Kecamatan Bogor Barat" }.take(80),
                kota = cfg.kota.trim().ifBlank { "Kota Bogor" }.take(80),
                provinsi = cfg.provinsi.trim().take(80),
                kodeSuratWilayah = cfg.kodeSuratWilayah.trim().ifBlank { "RT02-RW08" }.take(30),
                namaKetuaRt = cfg.namaKetuaRt.trim().ifBlank { "Ketua RT" }.take(80),
                namaSekretarisRt = cfg.namaSekretarisRt.trim().take(80),
                namaWakilKetuaRt = cfg.namaWakilKetuaRt.trim().take(80),
                catatanKewenangan = cfg.catatanKewenangan.trim()
                    .ifBlank { LetterTemplateConfig.DEFAULT_AUTHORITY_DISCLAIMER }.take(500),
                customTemplates = cfg.customTemplates.entries
                    .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                    .take(20)
                    .associate { it.key.trim() to it.value.trim().take(1600) }
            )
        }

        return pkg.copy(
            households = sanitizedHouseholds,
            residents = sanitizedResidents,
            announcements = sanitizedAnnouncements,
            letters = sanitizedLetters,
            dues = sanitizedDues,
            cashTransactions = sanitizedCash,
            duesConfig = sanitizedDuesConfig,
            letterConfig = sanitizedLetterConfig
        )
    }

    fun serializeBackupPackage(pkg: FirestoreBackupPackage): String {
        val root = linkedMapOf<String, Any?>(
            "schema" to pkg.schema,
            "version" to pkg.version,
            "exportedAtMillis" to pkg.exportedAtMillis,
            "exportedAtIso" to pkg.exportedAtIso,
            "wilayahLabel" to pkg.wilayahLabel,
            "counts" to linkedMapOf(
                "households" to pkg.households.size,
                "residents" to pkg.residents.size,
                "announcements" to pkg.announcements.size,
                "letters" to pkg.letters.size,
                "dues" to pkg.dues.size,
                "cashTransactions" to pkg.cashTransactions.size
            ),
            "collections" to linkedMapOf(
                "households" to pkg.households.map { householdToJsonMap(it) },
                "residents" to pkg.residents.map { residentToJsonMap(it) },
                "announcements" to pkg.announcements.map { announcementToJsonMap(it) },
                "letters" to pkg.letters.map { letterToJsonMap(it) },
                "dues" to pkg.dues.map { duesToJsonMap(it) },
                "cashTransactions" to pkg.cashTransactions.map { cashTxToJsonMap(it) }
            ),
            "settings" to linkedMapOf(
                "duesConfig" to pkg.duesConfig?.let { duesConfigToJsonMap(it) },
                "letterConfig" to pkg.letterConfig?.let { letterConfigToJsonMap(it) }
            )
        )
        return StringBuilder().apply {
            appendJsonValue(root, indent = 0)
        }.toString()
    }

    fun parseBackupPackage(jsonText: String): Result<FirestoreBackupPackage> {
        return try {
            val trimmed = jsonText.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("File JSON cadangan kosong."))
            }
            val parsed = JsonParser(trimmed).parseRoot()
            val root = parsed as? Map<*, *>
                ?: return Result.failure(IllegalArgumentException("Struktur utama JSON harus berupa objek."))

            val schema = root.str("schema")
            if (schema != BACKUP_SCHEMA) {
                return Result.failure(
                    IllegalArgumentException(
                        "Format file cadangan tidak dikenali (schema harus '$BACKUP_SCHEMA')."
                    )
                )
            }
            val version = root.intOr("version", 0)
            if (version !in 1..BACKUP_VERSION) {
                return Result.failure(
                    IllegalArgumentException("Versi cadangan ($version) tidak didukung aplikasi ini.")
                )
            }

            val exportedAtMillis = root.longOr("exportedAtMillis", 0L)
            val exportedAtIso = root.str("exportedAtIso")
            val wilayahLabel = root.str("wilayahLabel").ifBlank { "RT 02 RW 08 Kel. Pasir Kuda" }

            val collections = (root["collections"] as? Map<*, *>) ?: root
            val settings = (root["settings"] as? Map<*, *>) ?: emptyMap<String, Any?>()

            val households = (collections["households"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToHousehold) }
                ?: emptyList()
            val residents = (collections["residents"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToResident) }
                ?: emptyList()
            val announcements = (collections["announcements"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToAnnouncement) }
                ?: emptyList()
            val letters = (collections["letters"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToLetter) }
                ?: emptyList()
            val dues = (collections["dues"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToDues) }
                ?: emptyList()
            val cashTransactions = (collections["cashTransactions"] as? List<*>)
                ?.mapNotNull { (it as? Map<*, *>)?.let(::jsonMapToCashTx) }
                ?: emptyList()

            val duesConfig = (settings["duesConfig"] as? Map<*, *>)?.let(::jsonMapToDuesConfig)
            val letterConfig = (settings["letterConfig"] as? Map<*, *>)?.let(::jsonMapToLetterConfig)

            val rawPkg = FirestoreBackupPackage(
                schema = schema,
                version = version,
                exportedAtMillis = exportedAtMillis,
                exportedAtIso = exportedAtIso,
                wilayahLabel = wilayahLabel,
                households = households,
                residents = residents,
                announcements = announcements,
                letters = letters,
                dues = dues,
                cashTransactions = cashTransactions,
                duesConfig = duesConfig,
                letterConfig = letterConfig
            )
            Result.success(sanitizePackageForRestore(rawPkg))
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    "File JSON cadangan tidak valid: ${e.message ?: "kesalahan parsing JSON"}",
                    e
                )
            )
        }
    }

    private fun householdToJsonMap(h: Household): Map<String, Any?> = linkedMapOf(
        "id" to h.id,
        "nomorKk" to h.nomorKk,
        "kepalaKeluarga" to h.kepalaKeluarga,
        "alamat" to h.alamat,
        "nomorRumah" to h.nomorRumah,
        "statusRumah" to h.statusRumah,
        "sampleData" to h.sampleData
    )

    private fun jsonMapToHousehold(m: Map<*, *>): Household = Household(
        id = m.str("id"),
        nomorKk = m.str("nomorKk"),
        kepalaKeluarga = m.str("kepalaKeluarga"),
        alamat = m.str("alamat"),
        nomorRumah = m.str("nomorRumah"),
        statusRumah = m.str("statusRumah").ifBlank { StatusRumah.MILIK_SENDIRI.label },
        sampleData = m.boolOr("sampleData", false)
    )

    private fun residentToJsonMap(r: Resident): Map<String, Any?> = linkedMapOf(
        "id" to r.id,
        "kkId" to r.kkId,
        "nomorKk" to r.nomorKk,
        "nomorRumah" to r.nomorRumah,
        "nik" to r.nik,
        "namaLengkap" to r.namaLengkap,
        "tempatLahir" to r.tempatLahir,
        "tanggalLahir" to r.tanggalLahir,
        "jenisKelamin" to r.jenisKelamin,
        "agama" to r.agama,
        "statusPerkawinan" to r.statusPerkawinan,
        "pekerjaan" to r.pekerjaan,
        "statusDalamKeluarga" to r.statusDalamKeluarga,
        "statusTinggal" to r.statusTinggal,
        "lansia" to r.lansia,
        "balitaPosyandu" to r.balitaPosyandu,
        "disabilitas" to r.disabilitas,
        "penerimaBansos" to r.penerimaBansos,
        "jenisBansos" to r.jenisBansos,
        "catatanKhusus" to r.catatanKhusus,
        "sampleData" to r.sampleData
    )

    private fun jsonMapToResident(m: Map<*, *>): Resident = Resident(
        id = m.str("id"),
        kkId = m.str("kkId"),
        nomorKk = m.str("nomorKk"),
        nomorRumah = m.str("nomorRumah"),
        nik = m.str("nik"),
        namaLengkap = m.str("namaLengkap"),
        tempatLahir = m.str("tempatLahir"),
        tanggalLahir = m.str("tanggalLahir"),
        jenisKelamin = m.str("jenisKelamin").ifBlank { JenisKelamin.LAKI_LAKI.label },
        agama = m.str("agama").ifBlank { "Islam" },
        statusPerkawinan = m.str("statusPerkawinan").ifBlank { "Kawin" },
        pekerjaan = m.str("pekerjaan"),
        statusDalamKeluarga = m.str("statusDalamKeluarga").ifBlank { "Anggota Keluarga" },
        statusTinggal = m.str("statusTinggal").ifBlank { StatusTinggal.TETAP.label },
        lansia = m.boolOr("lansia", false),
        balitaPosyandu = m.boolOr("balitaPosyandu", false),
        disabilitas = m.boolOr("disabilitas", false),
        penerimaBansos = m.boolOr("penerimaBansos", false),
        jenisBansos = m.str("jenisBansos"),
        catatanKhusus = m.str("catatanKhusus"),
        sampleData = m.boolOr("sampleData", false)
    )

    private fun announcementToJsonMap(a: Announcement): Map<String, Any?> = linkedMapOf(
        "id" to a.id,
        "judul" to a.judul,
        "isi" to a.isi,
        "kategori" to a.kategori,
        "tanggalAgenda" to a.tanggalAgenda,
        "waktuAgenda" to a.waktuAgenda,
        "lokasi" to a.lokasi,
        "penanggungJawab" to a.penanggungJawab,
        "pinned" to a.pinned,
        "sampleData" to a.sampleData
    )

    private fun jsonMapToAnnouncement(m: Map<*, *>): Announcement = Announcement(
        id = m.str("id"),
        judul = m.str("judul"),
        isi = m.str("isi"),
        kategori = m.str("kategori").ifBlank { AnnouncementCategory.UMUM.label },
        tanggalAgenda = m.str("tanggalAgenda"),
        waktuAgenda = m.str("waktuAgenda"),
        lokasi = m.str("lokasi"),
        penanggungJawab = m.str("penanggungJawab"),
        pinned = m.boolOr("pinned", false),
        sampleData = m.boolOr("sampleData", false)
    )

    private fun letterToJsonMap(l: CoverLetter): Map<String, Any?> = linkedMapOf(
        "id" to l.id,
        "residentId" to l.residentId,
        "nomorSurat" to l.nomorSurat,
        "jenisSurat" to l.jenisSurat,
        "nik" to l.nik,
        "nomorKk" to l.nomorKk,
        "namaWarga" to l.namaWarga,
        "tempatTanggalLahir" to l.tempatTanggalLahir,
        "jenisKelamin" to l.jenisKelamin,
        "agama" to l.agama,
        "statusPerkawinan" to l.statusPerkawinan,
        "pekerjaan" to l.pekerjaan,
        "alamat" to l.alamat,
        "keperluan" to l.keperluan,
        "isiSurat" to l.isiSurat,
        "wilayahHeader" to l.wilayahHeader,
        "tanggalSurat" to l.tanggalSurat,
        "modePengajuan" to l.modePengajuan,
        "statusPersetujuan" to l.statusPersetujuan,
        "disetujuiOleh" to l.disetujuiOleh,
        "catatanKetuaRt" to l.catatanKetuaRt,
        "kewenanganPenandatangan" to l.kewenanganPenandatangan,
        "penandatanganNama" to l.penandatanganNama,
        "penandatanganJabatan" to l.penandatanganJabatan,
        "lampiranNama" to l.lampiranNama,
        "lampiranBase64" to l.lampiranBase64,
        "signedDigital" to l.signedDigital,
        "signatureCode" to l.signatureCode,
        "qrPayload" to l.qrPayload,
        "signedAtMillis" to l.signedAtMillis,
        "sampleData" to l.sampleData
    )

    private fun jsonMapToLetter(m: Map<*, *>): CoverLetter = CoverLetter(
        id = m.str("id"),
        residentId = m.str("residentId"),
        nomorSurat = m.str("nomorSurat"),
        jenisSurat = m.str("jenisSurat").ifBlank { LetterType.KTP.label },
        nik = m.str("nik"),
        nomorKk = m.str("nomorKk"),
        namaWarga = m.str("namaWarga"),
        tempatTanggalLahir = m.str("tempatTanggalLahir"),
        jenisKelamin = m.str("jenisKelamin").ifBlank { JenisKelamin.LAKI_LAKI.label },
        agama = m.str("agama").ifBlank { "Islam" },
        statusPerkawinan = m.str("statusPerkawinan").ifBlank { "Belum Kawin" },
        pekerjaan = m.str("pekerjaan"),
        alamat = m.str("alamat"),
        keperluan = m.str("keperluan"),
        isiSurat = m.str("isiSurat"),
        wilayahHeader = m.str("wilayahHeader"),
        tanggalSurat = m.str("tanggalSurat"),
        modePengajuan = m.str("modePengajuan").ifBlank { LetterSubmissionMode.PENGURUS.label },
        statusPersetujuan = m.str("statusPersetujuan").ifBlank { LetterApprovalStatus.DISETUJUI.label },
        disetujuiOleh = m.str("disetujuiOleh"),
        catatanKetuaRt = m.str("catatanKetuaRt"),
        kewenanganPenandatangan = m.str("kewenanganPenandatangan").ifBlank { LetterSignerAuthority.KETUA_RT.label },
        penandatanganNama = m.str("penandatanganNama"),
        penandatanganJabatan = m.str("penandatanganJabatan"),
        lampiranNama = m.str("lampiranNama"),
        lampiranBase64 = m.str("lampiranBase64"),
        signedDigital = m.boolOr("signedDigital", false),
        signatureCode = m.str("signatureCode"),
        qrPayload = m.str("qrPayload"),
        signedAtMillis = m.longOr("signedAtMillis", 0L),
        sampleData = m.boolOr("sampleData", false)
    )

    private fun duesToJsonMap(d: DuesRecord): Map<String, Any?> = linkedMapOf(
        "id" to d.id,
        "householdId" to d.householdId,
        "nomorKk" to d.nomorKk,
        "kepalaKeluarga" to d.kepalaKeluarga,
        "nomorRumah" to d.nomorRumah,
        "bulanTahun" to d.bulanTahun,
        "jenisIuran" to d.jenisIuran,
        "nominal" to d.nominal,
        "nominalDibayar" to d.nominalDibayar,
        "statusBayar" to d.statusBayar,
        "tanggalBayar" to d.tanggalBayar,
        "metodeBayar" to d.metodeBayar,
        "verifikasiBendahara" to d.verifikasiBendahara,
        "verifiedBy" to d.verifiedBy,
        "buktiTransferNama" to d.buktiTransferNama,
        "buktiTransferBase64" to d.buktiTransferBase64,
        "catatan" to d.catatan,
        "sampleData" to d.sampleData
    )

    private fun jsonMapToDues(m: Map<*, *>): DuesRecord = DuesRecord(
        id = m.str("id"),
        householdId = m.str("householdId"),
        nomorKk = m.str("nomorKk"),
        kepalaKeluarga = m.str("kepalaKeluarga"),
        nomorRumah = m.str("nomorRumah"),
        bulanTahun = m.str("bulanTahun").ifBlank { FinanceReportHelper.currentBulanTahun() },
        jenisIuran = m.str("jenisIuran").ifBlank { DuesType.BULANAN.label },
        nominal = m.longOr("nominal", 50_000L),
        nominalDibayar = m.longOr("nominalDibayar", 0L),
        statusBayar = m.str("statusBayar").ifBlank { DuesPaymentStatus.BELUM_LUNAS.label },
        tanggalBayar = m.str("tanggalBayar"),
        metodeBayar = m.str("metodeBayar"),
        verifikasiBendahara = m.str("verifikasiBendahara").ifBlank { TreasurerVerifyStatus.BELUM.label },
        verifiedBy = m.str("verifiedBy"),
        buktiTransferNama = m.str("buktiTransferNama"),
        buktiTransferBase64 = m.str("buktiTransferBase64"),
        catatan = m.str("catatan"),
        sampleData = m.boolOr("sampleData", false)
    )

    private fun cashTxToJsonMap(c: CashTransaction): Map<String, Any?> = linkedMapOf(
        "id" to c.id,
        "tipe" to c.tipe,
        "kategori" to c.kategori,
        "judul" to c.judul,
        "deskripsi" to c.deskripsi,
        "nominal" to c.nominal,
        "tanggalTransaksi" to c.tanggalTransaksi,
        "bulanTahun" to c.bulanTahun,
        "picNama" to c.picNama,
        "terkaitKkId" to c.terkaitKkId,
        "terkaitDuesId" to c.terkaitDuesId,
        "statusPersetujuan" to c.statusPersetujuan,
        "disetujuiOleh" to c.disetujuiOleh,
        "buktiFotoNama" to c.buktiFotoNama,
        "buktiFotoBase64" to c.buktiFotoBase64,
        "sampleData" to c.sampleData
    )

    private fun jsonMapToCashTx(m: Map<*, *>): CashTransaction = CashTransaction(
        id = m.str("id"),
        tipe = m.str("tipe").ifBlank { CashFlowType.PEMASUKAN.label },
        kategori = m.str("kategori").ifBlank { CashCategory.IURAN_BULANAN_WARGA.label },
        judul = m.str("judul"),
        deskripsi = m.str("deskripsi"),
        nominal = m.longOr("nominal", 0L),
        tanggalTransaksi = m.str("tanggalTransaksi"),
        bulanTahun = m.str("bulanTahun"),
        picNama = m.str("picNama"),
        terkaitKkId = m.str("terkaitKkId"),
        terkaitDuesId = m.str("terkaitDuesId"),
        statusPersetujuan = m.str("statusPersetujuan").ifBlank { ExpenseApprovalStatus.DISETUJUI.label },
        disetujuiOleh = m.str("disetujuiOleh"),
        buktiFotoNama = m.str("buktiFotoNama"),
        buktiFotoBase64 = m.str("buktiFotoBase64"),
        sampleData = m.boolOr("sampleData", false)
    )

    private fun duesConfigToJsonMap(cfg: DuesConfig): Map<String, Any?> = linkedMapOf(
        "id" to cfg.id,
        "tarifBulanan" to cfg.tarifBulanan,
        "tarifKeamanan" to cfg.tarifKeamanan,
        "tarifKebersihan" to cfg.tarifKebersihan,
        "tarifSosial" to cfg.tarifSosial,
        "tarifKegiatan" to cfg.tarifKegiatan,
        "jatuhTempoHari" to cfg.jatuhTempoHari,
        "namaBankRekening" to cfg.namaBankRekening,
        "qrisPayloadOrLink" to cfg.qrisPayloadOrLink,
        "namaBendahara" to cfg.namaBendahara,
        "namaKetuaRt" to cfg.namaKetuaRt
    )

    private fun jsonMapToDuesConfig(m: Map<*, *>): DuesConfig = DuesConfig(
        id = "config",
        tarifBulanan = m.longOr("tarifBulanan", 50_000L),
        tarifKeamanan = m.longOr("tarifKeamanan", 25_000L),
        tarifKebersihan = m.longOr("tarifKebersihan", 20_000L),
        tarifSosial = m.longOr("tarifSosial", 10_000L),
        tarifKegiatan = m.longOr("tarifKegiatan", 30_000L),
        jatuhTempoHari = m.intOr("jatuhTempoHari", 10),
        namaBankRekening = m.str("namaBankRekening"),
        qrisPayloadOrLink = m.str("qrisPayloadOrLink"),
        namaBendahara = m.str("namaBendahara").ifBlank { "Bendahara RT 02" },
        namaKetuaRt = m.str("namaKetuaRt").ifBlank { "Ketua RT 02 RW 08" }
    )

    private fun letterConfigToJsonMap(cfg: LetterTemplateConfig): Map<String, Any?> = linkedMapOf(
        "id" to cfg.id,
        "rtLabel" to cfg.rtLabel,
        "rwLabel" to cfg.rwLabel,
        "kelurahan" to cfg.kelurahan,
        "kecamatan" to cfg.kecamatan,
        "kota" to cfg.kota,
        "provinsi" to cfg.provinsi,
        "kodeSuratWilayah" to cfg.kodeSuratWilayah,
        "namaKetuaRt" to cfg.namaKetuaRt,
        "namaSekretarisRt" to cfg.namaSekretarisRt,
        "namaWakilKetuaRt" to cfg.namaWakilKetuaRt,
        "catatanKewenangan" to cfg.catatanKewenangan,
        "customTemplates" to cfg.customTemplates
    )

    private fun jsonMapToLetterConfig(m: Map<*, *>): LetterTemplateConfig {
        val rawTemplates = (m["customTemplates"] as? Map<*, *>) ?: emptyMap<String, Any?>()
        val parsedTemplates = buildMap<String, String> {
            rawTemplates.forEach { (k, v) ->
                val key = k?.toString()?.trim().orEmpty()
                val value = v?.toString().orEmpty()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    put(key, value)
                }
            }
        }
        return LetterTemplateConfig(
            id = "config",
            rtLabel = m.str("rtLabel").ifBlank { "RT 02" },
            rwLabel = m.str("rwLabel").ifBlank { "RW 08" },
            kelurahan = m.str("kelurahan").ifBlank { "Kelurahan Pasir Kuda" },
            kecamatan = m.str("kecamatan").ifBlank { "Kecamatan Bogor Barat" },
            kota = m.str("kota").ifBlank { "Kota Bogor" },
            provinsi = m.str("provinsi"),
            kodeSuratWilayah = m.str("kodeSuratWilayah").ifBlank { "RT02-RW08" },
            namaKetuaRt = m.str("namaKetuaRt").ifBlank { "Bpk. Ahmad Fauzi" },
            namaSekretarisRt = m.str("namaSekretarisRt"),
            namaWakilKetuaRt = m.str("namaWakilKetuaRt"),
            catatanKewenangan = m.str("catatanKewenangan")
                .ifBlank { LetterTemplateConfig.DEFAULT_AUTHORITY_DISCLAIMER },
            customTemplates = parsedTemplates
        )
    }

    private fun Map<*, *>.str(key: String): String =
        (this[key] as? String) ?: (this[key]?.takeIf { it !is Map<*, *> && it !is List<*> }?.toString() ?: "")

    private fun Map<*, *>.boolOr(key: String, default: Boolean): Boolean = when (val v = this[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> default
    }

    private fun Map<*, *>.longOr(key: String, default: Long): Long = when (val v = this[key]) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: default
        else -> default
    }

    private fun Map<*, *>.intOr(key: String, default: Int): Int = when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: default
        else -> default
    }

    // Pure-Kotlin RFC-8259 JSON Writer (zero Android org.json stub dependencies in JVM tests)
    private fun StringBuilder.appendJsonValue(value: Any?, indent: Int) {
        when (value) {
            null -> append("null")
            is Boolean -> append(value.toString())
            is Number -> append(value.toString())
            is String -> appendJsonString(value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    append("{}")
                } else {
                    append("{\n")
                    val entries = value.entries.toList()
                    entries.forEachIndexed { idx, (k, v) ->
                        appendIndent(indent + 2)
                        appendJsonString(k?.toString().orEmpty())
                        append(": ")
                        appendJsonValue(v, indent + 2)
                        if (idx < entries.lastIndex) append(",")
                        append("\n")
                    }
                    appendIndent(indent)
                    append("}")
                }
            }
            is List<*> -> {
                if (value.isEmpty()) {
                    append("[]")
                } else {
                    append("[\n")
                    value.forEachIndexed { idx, item ->
                        appendIndent(indent + 2)
                        appendJsonValue(item, indent + 2)
                        if (idx < value.lastIndex) append(",")
                        append("\n")
                    }
                    appendIndent(indent)
                    append("]")
                }
            }
            else -> appendJsonString(value.toString())
        }
    }

    private fun StringBuilder.appendIndent(count: Int) {
        repeat(count) { append(' ') }
    }

    private fun StringBuilder.appendJsonString(raw: String) {
        append('"')
        raw.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    // Pure-Kotlin RFC-8259 JSON Parser
    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            if (pos < src.length) {
                throw IllegalArgumentException("Karakter tak terduga di posisi $pos")
            }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Akhir teks JSON tak terduga")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Token JSON tidak valid '$ch' di posisi $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val result = linkedMapOf<String, Any?>()
            if (peek() == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw IllegalArgumentException("Kunci string diharapkan di posisi $pos")
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                result[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("Diharapkan ',' atau '}' di posisi $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val result = mutableListOf<Any?>()
            if (peek() == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("Diharapkan ',' atau ']' di posisi $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Escape string belum selesai")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw IllegalArgumentException("Escape unicode tidak lengkap di posisi $pos")
                                }
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Hex unicode tidak valid '$hex'")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Karakter escape tidak valid '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("String JSON tidak ditutup tanda kutip")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            if (pos >= src.length || src[pos] !in '0'..'9') {
                throw IllegalArgumentException("Angka JSON tidak valid di posisi $start")
            }
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isDecimal = false
            if (pos < src.length && src[pos] == '.') {
                isDecimal = true
                pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Desimal JSON tidak valid di posisi $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isDecimal = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Eksponen JSON tidak valid di posisi $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isDecimal) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Angka desimal tidak valid '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Angka bulat tidak valid '$token'")
            }
        }

        private fun <T> parseLiteral(expected: String, result: T): T {
            if (!src.startsWith(expected, pos)) {
                throw IllegalArgumentException("Token tidak valid di posisi $pos, diharapkan '$expected'")
            }
            pos += expected.length
            return result
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Diharapkan '$ch' di posisi $pos")
            }
            pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
