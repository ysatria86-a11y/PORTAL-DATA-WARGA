package com.example

import com.example.data.backup.FirestoreBackupHelper
import com.example.data.backup.FirestoreBackupPackage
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
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSignerAuthority
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.TreasurerVerifyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreBackupHelperTest {

    @Test
    fun serializeAndParseRoundTrip_preservesAllCollectionsAndConfigs() {
        val original = FirestoreBackupPackage(
            exportedAtMillis = 1764000000000L,
            exportedAtIso = FirestoreBackupHelper.formatIsoUtc(1764000000000L),
            wilayahLabel = "RT 02 RW 08 Kel. Pasir Kuda",
            households = listOf(
                Household(
                    id = "kk_001",
                    nomorKk = "3271041234560001",
                    kepalaKeluarga = "Budi \"Pak RT\" Santoso",
                    alamat = "Jl. Pasir Kuda No. 12\nBlok B",
                    nomorRumah = "12B",
                    statusRumah = StatusRumah.MILIK_SENDIRI.label,
                    sampleData = false
                )
            ),
            residents = listOf(
                Resident(
                    id = "warga_001",
                    kkId = "kk_001",
                    nomorKk = "3271041234560001",
                    nomorRumah = "12B",
                    nik = "3271041234560002",
                    namaLengkap = "Budi Santoso",
                    tempatLahir = "Bogor",
                    tanggalLahir = "14-05-1962",
                    jenisKelamin = JenisKelamin.LAKI_LAKI.label,
                    agama = "Islam",
                    statusPerkawinan = "Kawin",
                    pekerjaan = "Wiraswasta",
                    statusDalamKeluarga = "Kepala Keluarga",
                    statusTinggal = StatusTinggal.TETAP.label,
                    lansia = true,
                    balitaPosyandu = false,
                    disabilitas = false,
                    penerimaBansos = true,
                    jenisBansos = "BPJS PBI / KIS",
                    catatanKhusus = "Kontrol rutin Puskesmas\tbulanan",
                    sampleData = false
                )
            ),
            announcements = listOf(
                Announcement(
                    id = "info_001",
                    judul = "Kerja Bakti Minggu Pagi",
                    isi = "Membersihkan saluran air & taman RT.",
                    kategori = AnnouncementCategory.KERJA_BAKTI.label,
                    tanggalAgenda = "29-11-2026",
                    waktuAgenda = "07:00 WIB",
                    lokasi = "Balai RT 02",
                    penanggungJawab = "Ketua RT",
                    pinned = true,
                    sampleData = false
                )
            ),
            letters = listOf(
                CoverLetter(
                    id = "surat_001",
                    residentId = "warga_001",
                    nomorSurat = "001/RT02-RW08/XI/2026",
                    jenisSurat = LetterType.DOMISILI.label,
                    nik = "3271041234560002",
                    nomorKk = "3271041234560001",
                    namaWarga = "Budi Santoso",
                    tempatTanggalLahir = "Bogor, 14-05-1962",
                    jenisKelamin = JenisKelamin.LAKI_LAKI.label,
                    agama = "Islam",
                    statusPerkawinan = "Kawin",
                    pekerjaan = "Wiraswasta",
                    alamat = "Jl. Pasir Kuda No. 12B",
                    keperluan = "Administrasi perbankan",
                    isiSurat = "Menerangkan warga berdomisili di RT 02 RW 08.",
                    wilayahHeader = "RT 02 / RW 08",
                    tanggalSurat = "24 November 2026",
                    modePengajuan = LetterSubmissionMode.ONLINE_WARGA.label,
                    statusPersetujuan = LetterApprovalStatus.DISETUJUI.label,
                    disetujuiOleh = "Bpk. Ahmad Fauzi",
                    catatanKetuaRt = "Disetujui sesuai data KK",
                    kewenanganPenandatangan = LetterSignerAuthority.KETUA_RT.label,
                    penandatanganNama = "Bpk. Ahmad Fauzi",
                    penandatanganJabatan = "Ketua RT 02 RW 08",
                    lampiranNama = "ktp_budi.jpg",
                    lampiranBase64 = "AAAA",
                    signedDigital = true,
                    signatureCode = "RT02-ABCD-1234-EF56",
                    qrPayload = "RT02RW08|SAH|NO:001/RT02-RW08/XI/2026",
                    signedAtMillis = 1764000000123L,
                    sampleData = false
                )
            ),
            dues = listOf(
                DuesRecord(
                    id = "dues_2026-11_bulanan_kk_001",
                    householdId = "kk_001",
                    nomorKk = "3271041234560001",
                    kepalaKeluarga = "Budi Santoso",
                    nomorRumah = "12B",
                    bulanTahun = "2026-11",
                    jenisIuran = DuesType.BULANAN.label,
                    nominal = 50_000L,
                    nominalDibayar = 50_000L,
                    statusBayar = DuesPaymentStatus.LUNAS.label,
                    tanggalBayar = "10-11-2026",
                    metodeBayar = "Transfer Bank",
                    verifikasiBendahara = TreasurerVerifyStatus.TERVERIFIKASI.label,
                    verifiedBy = "Bendahara RT 02",
                    buktiTransferNama = "tf.png",
                    buktiTransferBase64 = "BBBB",
                    catatan = "Lunas tepat waktu",
                    sampleData = false
                )
            ),
            cashTransactions = listOf(
                CashTransaction(
                    id = "kas_001",
                    tipe = CashFlowType.PEMASUKAN.label,
                    kategori = CashCategory.IURAN_BULANAN_WARGA.label,
                    judul = "Iuran Bulanan Budi Santoso",
                    deskripsi = "Pembayaran iuran November",
                    nominal = 50_000L,
                    tanggalTransaksi = "10-11-2026",
                    bulanTahun = "2026-11",
                    picNama = "Bendahara RT 02",
                    terkaitKkId = "kk_001",
                    terkaitDuesId = "dues_2026-11_bulanan_kk_001",
                    statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
                    disetujuiOleh = "Bendahara RT 02",
                    buktiFotoNama = "nota.jpg",
                    buktiFotoBase64 = "CCCC",
                    sampleData = false
                )
            ),
            duesConfig = DuesConfig(
                tarifBulanan = 60_000L,
                tarifKeamanan = 30_000L,
                tarifKebersihan = 25_000L,
                tarifSosial = 15_000L,
                tarifKegiatan = 40_000L,
                jatuhTempoHari = 15,
                namaBankRekening = "Mandiri 987654321",
                qrisPayloadOrLink = "https://qris.rt02.id",
                namaBendahara = "Ibu Siti",
                namaKetuaRt = "Bpk. Ahmad Fauzi"
            ),
            letterConfig = LetterTemplateConfig(
                rtLabel = "RT 02",
                rwLabel = "RW 08",
                kelurahan = "Kelurahan Pasir Kuda",
                kecamatan = "Kecamatan Bogor Barat",
                kota = "Kota Bogor",
                provinsi = "Jawa Barat",
                kodeSuratWilayah = "RT02-RW08",
                namaKetuaRt = "Bpk. Ahmad Fauzi",
                namaSekretarisRt = "Bpk. Rudi Hartono",
                namaWakilKetuaRt = "Bpk. Hendra Wijaya",
                customTemplates = mapOf(
                    "DOMISILI" to "Template khusus domisili {NAMA} di {RT_RW}."
                )
            )
        )

        val jsonText = FirestoreBackupHelper.serializeBackupPackage(original)
        val parsed = FirestoreBackupHelper.parseBackupPackage(jsonText).getOrThrow()

        assertEquals(6, parsed.totalDocuments)
        assertEquals(2, parsed.configCount)
        assertEquals("Budi \"Pak RT\" Santoso", parsed.households.first().kepalaKeluarga)
        assertEquals("Jl. Pasir Kuda No. 12\nBlok B", parsed.households.first().alamat)
        assertTrue(parsed.residents.first().lansia)
        assertEquals("Kontrol rutin Puskesmas\tbulanan", parsed.residents.first().catatanKhusus)
        assertTrue(parsed.announcements.first().pinned)
        assertTrue(parsed.letters.first().signedDigital)
        assertEquals("RT02-ABCD-1234-EF56", parsed.letters.first().signatureCode)
        assertEquals(50_000L, parsed.dues.first().nominalDibayar)
        assertEquals("dues_2026-11_bulanan_kk_001", parsed.cashTransactions.first().terkaitDuesId)
        assertNotNull(parsed.duesConfig)
        assertEquals(60_000L, parsed.duesConfig?.tarifBulanan)
        assertEquals(
            "Template khusus domisili {NAMA} di {RT_RW}.",
            parsed.letterConfig?.customTemplates?.get("DOMISILI")
        )
    }

    @Test
    fun parseBackupPackage_rejectsInvalidSchemaOrMalformedJson() {
        val emptyResult = FirestoreBackupHelper.parseBackupPackage("   ")
        assertTrue(emptyResult.isFailure)

        val wrongSchema = FirestoreBackupHelper.parseBackupPackage("""{"schema":"other-app","version":1}""")
        assertTrue(wrongSchema.isFailure)

        val futureVersion = FirestoreBackupHelper.parseBackupPackage(
            """{"schema":"${FirestoreBackupHelper.BACKUP_SCHEMA}","version":99}"""
        )
        assertTrue(futureVersion.isFailure)

        val malformed = FirestoreBackupHelper.parseBackupPackage("""{"schema":""")
        assertTrue(malformed.isFailure)
    }

    @Test
    fun sanitizePackageForRestore_fixesInvalidDocIdsRemapsReferencesAndEnforcesRulesInvariants() {
        val raw = FirestoreBackupPackage(
            households = listOf(
                Household(
                    id = "kk/invalid id#1",
                    nomorKk = "",
                    kepalaKeluarga = "",
                    nomorRumah = ""
                )
            ),
            residents = listOf(
                Resident(
                    id = "warga.bad@id",
                    kkId = "kk/invalid id#1",
                    nomorKk = "3271000000000001",
                    nik = "3271000000000002",
                    namaLengkap = "Siti Aminah"
                )
            ),
            letters = listOf(
                CoverLetter(
                    id = "surat/1",
                    residentId = "warga.bad@id",
                    nomorSurat = "002/RT02/XI/2026",
                    nik = "3271000000000002",
                    namaWarga = "Siti Aminah",
                    alamat = "Blok A1",
                    keperluan = "KTP",
                    tanggalSurat = "24 Nov 2026",
                    statusPersetujuan = LetterApprovalStatus.MENUNGGU.label,
                    signedDigital = true,
                    signatureCode = "SHOULD-BE-CLEARED"
                )
            ),
            dues = listOf(
                DuesRecord(
                    id = "dues 2026/11",
                    householdId = "kk/invalid id#1",
                    nomorKk = "3271000000000001",
                    kepalaKeluarga = "Kepala",
                    bulanTahun = "invalid-month",
                    nominal = 50_000L,
                    nominalDibayar = 50_000L
                )
            ),
            cashTransactions = listOf(
                CashTransaction(
                    id = "kas*1",
                    judul = "",
                    nominal = 0L,
                    tanggalTransaksi = "",
                    bulanTahun = "invalid",
                    terkaitKkId = "kk/invalid id#1",
                    terkaitDuesId = "dues 2026/11"
                )
            )
        )

        val sanitized = FirestoreBackupHelper.sanitizePackageForRestore(raw)
        val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        val kk = sanitized.households.first()
        val res = sanitized.residents.first()
        val letter = sanitized.letters.first()
        val dues = sanitized.dues.first()
        val cash = sanitized.cashTransactions.first()

        assertTrue(validIdRegex.matches(kk.id))
        assertTrue(validIdRegex.matches(res.id))
        assertTrue(validIdRegex.matches(letter.id))
        assertTrue(validIdRegex.matches(dues.id))
        assertTrue(validIdRegex.matches(cash.id))

        assertEquals(kk.id, res.kkId)
        assertEquals(res.id, letter.residentId)
        assertEquals(kk.id, dues.householdId)
        assertEquals(kk.id, cash.terkaitKkId)
        assertEquals(dues.id, cash.terkaitDuesId)

        assertEquals("-", kk.nomorRumah)
        assertFalse(letter.signedDigital)
        assertEquals("", letter.signatureCode)
        assertEquals(DuesPaymentStatus.LUNAS.label, dues.statusBayar)
        assertTrue(Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(dues.bulanTahun))
        assertTrue(cash.nominal >= 1L)
        assertTrue(cash.judul.isNotBlank())
        assertTrue(Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(cash.bulanTahun))
    }
}
