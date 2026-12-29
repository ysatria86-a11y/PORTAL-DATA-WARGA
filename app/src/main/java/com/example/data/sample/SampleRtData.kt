package com.example.data.sample

import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.CashCategory
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.CoverLetter
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentMethod
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinanceReportHelper
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.LetterSignatureHelper
import com.example.data.model.LetterType
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.TreasurerVerifyStatus

object SampleRtData {
    val sampleHouseholds: List<Pair<String, Household>> = listOf(
        "sample_kk_01" to Household(
            nomorKk = "3271041205800001",
            kepalaKeluarga = "Hendra Wijaya",
            alamat = "Jl. Pasir Kuda Raya No. 04, RT 02 RW 08",
            nomorRumah = "04",
            statusRumah = StatusRumah.MILIK_SENDIRI.label,
            sampleData = true
        ),
        "sample_kk_02" to Household(
            nomorKk = "3271042108860002",
            kepalaKeluarga = "Siti Aminah",
            alamat = "Gg. Melati No. 09, RT 02 RW 08",
            nomorRumah = "09",
            statusRumah = StatusRumah.MILIK_SENDIRI.label,
            sampleData = true
        ),
        "sample_kk_03" to Household(
            nomorKk = "3271040511910003",
            kepalaKeluarga = "Ahmad Fauzi",
            alamat = "Jl. Pasir Kuda Blok B No. 12A, RT 02 RW 08",
            nomorRumah = "12A",
            statusRumah = StatusRumah.KONTRAK.label,
            sampleData = true
        ),
        "sample_kk_04" to Household(
            nomorKk = "3271041803950004",
            kepalaKeluarga = "Dian Permatasari",
            alamat = "Gg. Anggrek Kost Putri/Campur No. 18, RT 02 RW 08",
            nomorRumah = "18",
            statusRumah = StatusRumah.KOST.label,
            sampleData = true
        ),
        "sample_kk_05" to Household(
            nomorKk = "3271040907780005",
            kepalaKeluarga = "Bambang Sutrisno",
            alamat = "Jl. Pasir Kuda Dalam No. 22, RT 02 RW 08",
            nomorRumah = "22",
            statusRumah = StatusRumah.MILIK_SENDIRI.label,
            sampleData = true
        )
    )

    val sampleResidents: List<Pair<String, Resident>> = listOf(
        "sample_warga_01" to Resident(
            kkId = "sample_kk_01",
            nomorKk = "3271041205800001",
            nomorRumah = "04",
            nik = "3271041205800001",
            namaLengkap = "Hendra Wijaya",
            tempatLahir = "Bogor",
            tanggalLahir = "12-05-1980",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Karyawan Swasta",
            statusDalamKeluarga = "Kepala Keluarga",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_02" to Resident(
            kkId = "sample_kk_01",
            nomorKk = "3271041205800001",
            nomorRumah = "04",
            nik = "3271045409830002",
            namaLengkap = "Rina Kartika",
            tempatLahir = "Bandung",
            tanggalLahir = "14-09-1983",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Ibu Rumah Tangga",
            statusDalamKeluarga = "Istri",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_03" to Resident(
            kkId = "sample_kk_01",
            nomorKk = "3271041205800001",
            nomorRumah = "04",
            nik = "3271040703080001",
            namaLengkap = "Rafi Pratama Wijaya",
            tempatLahir = "Bogor",
            tanggalLahir = "07-03-2008",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Pelajar/Mahasiswa",
            statusDalamKeluarga = "Anak",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_04" to Resident(
            kkId = "sample_kk_02",
            nomorKk = "3271042108860002",
            nomorRumah = "09",
            nik = "3271046108750003",
            namaLengkap = "Siti Aminah",
            tempatLahir = "Bogor",
            tanggalLahir = "21-08-1975",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Islam",
            statusPerkawinan = "Cerai Mati",
            pekerjaan = "Wiraswasta",
            statusDalamKeluarga = "Kepala Keluarga",
            statusTinggal = StatusTinggal.TETAP.label,
            penerimaBansos = true,
            jenisBansos = "BPNT / Sembako",
            catatanKhusus = "KPM BPNT aktif RT 02 RW 08",
            sampleData = true
        ),
        "sample_warga_05" to Resident(
            kkId = "sample_kk_02",
            nomorKk = "3271042108860002",
            nomorRumah = "09",
            nik = "3271045506020004",
            namaLengkap = "Nadia Putri",
            tempatLahir = "Bogor",
            tanggalLahir = "15-06-2002",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Islam",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Pelajar/Mahasiswa",
            statusDalamKeluarga = "Anak",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_06" to Resident(
            kkId = "sample_kk_03",
            nomorKk = "3271040511910003",
            nomorRumah = "12A",
            nik = "3201020511910008",
            namaLengkap = "Ahmad Fauzi",
            tempatLahir = "Garut",
            tanggalLahir = "05-11-1991",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Teknisi Jaringan",
            statusDalamKeluarga = "Kepala Keluarga",
            statusTinggal = StatusTinggal.SEMENTARA.label,
            sampleData = true
        ),
        "sample_warga_07" to Resident(
            kkId = "sample_kk_03",
            nomorKk = "3271040511910003",
            nomorRumah = "12A",
            nik = "3201024804930005",
            namaLengkap = "Lestari Wulandari",
            tempatLahir = "Tasikmalaya",
            tanggalLahir = "08-04-1993",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Guru Honorer",
            statusDalamKeluarga = "Istri",
            statusTinggal = StatusTinggal.SEMENTARA.label,
            sampleData = true
        ),
        "sample_warga_08" to Resident(
            kkId = "sample_kk_04",
            nomorKk = "3271041803950004",
            nomorRumah = "18",
            nik = "3374015803980002",
            namaLengkap = "Dian Permatasari",
            tempatLahir = "Semarang",
            tanggalLahir = "18-03-1998",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Kristen",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Desainer Grafis",
            statusDalamKeluarga = "Penghuni Kost",
            statusTinggal = StatusTinggal.SEMENTARA.label,
            sampleData = true
        ),
        "sample_warga_09" to Resident(
            kkId = "sample_kk_04",
            nomorKk = "3271041803950004",
            nomorRumah = "18",
            nik = "3216021107990006",
            namaLengkap = "Bagas Nugroho",
            tempatLahir = "Bekasi",
            tanggalLahir = "11-07-1999",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Staf Administrasi",
            statusDalamKeluarga = "Penghuni Kost",
            statusTinggal = StatusTinggal.SEMENTARA.label,
            sampleData = true
        ),
        "sample_warga_10" to Resident(
            kkId = "sample_kk_05",
            nomorKk = "3271040907780005",
            nomorRumah = "22",
            nik = "3271040907780005",
            namaLengkap = "Bambang Sutrisno",
            tempatLahir = "Solo",
            tanggalLahir = "09-07-1978",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Katolik",
            statusPerkawinan = "Kawin",
            pekerjaan = "Pegawai Negeri Sipil",
            statusDalamKeluarga = "Kepala Keluarga",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_11" to Resident(
            kkId = "sample_kk_05",
            nomorKk = "3271040907780005",
            nomorRumah = "22",
            nik = "3271044312800007",
            namaLengkap = "Maria Susanti",
            tempatLahir = "Yogyakarta",
            tanggalLahir = "03-12-1980",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Katolik",
            statusPerkawinan = "Kawin",
            pekerjaan = "Perawat",
            statusDalamKeluarga = "Istri",
            statusTinggal = StatusTinggal.TETAP.label,
            sampleData = true
        ),
        "sample_warga_12" to Resident(
            kkId = "sample_kk_05",
            nomorKk = "3271040907780005",
            nomorRumah = "22",
            nik = "3271042001010009",
            namaLengkap = "Dimas Saputra",
            tempatLahir = "Bogor",
            tanggalLahir = "20-01-2001",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Katolik",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Karyawan Swasta",
            statusDalamKeluarga = "Anak",
            statusTinggal = StatusTinggal.PINDAH.label,
            sampleData = true
        ),
        "sample_warga_13" to Resident(
            kkId = "sample_kk_01",
            nomorKk = "3271041205800001",
            nomorRumah = "04",
            nik = "3271041402230001",
            namaLengkap = "Zaydan Alfarizi Wijaya",
            tempatLahir = "Bogor",
            tanggalLahir = "14-02-2023",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Belum Kawin",
            pekerjaan = "Belum Sekolah",
            statusDalamKeluarga = "Anak",
            statusTinggal = StatusTinggal.TETAP.label,
            balitaPosyandu = true,
            catatanKhusus = "Posyandu Melati RW 08 • Timbang & imunisasi rutin",
            sampleData = true
        ),
        "sample_warga_14" to Resident(
            kkId = "sample_kk_02",
            nomorKk = "3271042108860002",
            nomorRumah = "09",
            nik = "3271040304540001",
            namaLengkap = "Maman Suparman",
            tempatLahir = "Bogor",
            tanggalLahir = "03-04-1954",
            jenisKelamin = JenisKelamin.LAKI_LAKI.label,
            agama = "Islam",
            statusPerkawinan = "Cerai Mati",
            pekerjaan = "Pensiunan",
            statusDalamKeluarga = "Orang Tua",
            statusTinggal = StatusTinggal.TETAP.label,
            lansia = true,
            disabilitas = true,
            penerimaBansos = true,
            jenisBansos = "PKH",
            catatanKhusus = "Lansia & disabilitas fisik • Prioritas Posbindu & kunjungan kader",
            sampleData = true
        )
    )

    val sampleAnnouncements: List<Pair<String, Announcement>> = listOf(
        "sample_info_01" to Announcement(
            judul = "Kerja Bakti Pembersihan Saluran Air & Fogging RT 02",
            isi = "Dimohon kehadiran seluruh warga RT 02 RW 08 untuk kerja bakti pembersihan selokan utama dan persiapan fogging antisipasi DBD. Harap membawa cangkul, sapu lidi, atau kantong sampah.",
            kategori = AnnouncementCategory.KERJA_BAKTI.label,
            tanggalAgenda = "Minggu, 01 Des 2026",
            waktuAgenda = "07:00 - 10:00 WIB",
            lokasi = "Lapangan Pos Kamling RT 02",
            penanggungJawab = "Ketua RT 02 & Seksi Kebersihan",
            pinned = true,
            sampleData = true
        ),
        "sample_info_02" to Announcement(
            judul = "Jadwal Posyandu Melati RW 08 (Balita & Lansia)",
            isi = "Penimbangan balita, pemberian vitamin A, imunisasi rutin, serta pemeriksaan tekanan darah Posbindu Lansia. Harap membawa buku KIA/KMS dan fotokopi KK.",
            kategori = AnnouncementCategory.POSYANDU.label,
            tanggalAgenda = "Rabu, 04 Des 2026",
            waktuAgenda = "08:30 - 11:30 WIB",
            lokasi = "Balai Posyandu Melati RW 08",
            penanggungJawab = "Kader Posyandu & Bidan Desa",
            pinned = false,
            sampleData = true
        ),
        "sample_info_03" to Announcement(
            judul = "Rapat Rutin Bulanan Pengurus & Warga RT 02",
            isi = "Agenda pembahasan laporan kas RT bulan berjalan, jadwal ronda malam sektor 2, pemutakhiran data warga kontrakan/kost baru, serta persiapan administrasi akhir tahun.",
            kategori = AnnouncementCategory.RAPAT_RT.label,
            tanggalAgenda = "Sabtu, 07 Des 2026",
            waktuAgenda = "19:30 - 21:30 WIB",
            lokasi = "Balai Pertemuan RT 02",
            penanggungJawab = "Pengurus RT 02 RW 08",
            pinned = false,
            sampleData = true
        ),
        "sample_info_04" to Announcement(
            judul = "Siaga Cuaca Ekstrem & Pemeliharaan Jaringan Listrik",
            isi = "Diimbau kepada warga untuk memangkas dahan pohon di dekat kabel listrik depan rumah dan memastikan saluran air depan rumah tidak tersumbat menjelang hujan lebat sore hari.",
            kategori = AnnouncementCategory.DARURAT.label,
            tanggalAgenda = "Berlaku Minggu Ini",
            waktuAgenda = "Siaga 24 Jam",
            lokasi = "Seluruh Gang RT 02 RW 08",
            penanggungJawab = "Seksi Keamanan & Ronda RT 02",
            pinned = true,
            sampleData = true
        )
    )

    val defaultLetterConfig: com.example.data.model.LetterTemplateConfig =
        com.example.data.model.LetterTemplateConfig(id = "config")

    val sampleLetters: List<Pair<String, CoverLetter>> = listOf(
        "sample_surat_01" to LetterSignatureHelper.createSignedSnapshot(
            draft = CoverLetter(
                residentId = "sample_warga_01",
                nomorSurat = "001/RT02-RW08/XI/2026",
                jenisSurat = LetterType.SKCK.label,
                nik = "3271041205800001",
                nomorKk = "3271041205800001",
                namaWarga = "Hendra Wijaya",
                tempatTanggalLahir = "Bogor, 12-05-1980",
                jenisKelamin = JenisKelamin.LAKI_LAKI.label,
                agama = "Islam",
                statusPerkawinan = "Kawin",
                pekerjaan = "Karyawan Swasta",
                alamat = "Jl. Pasir Kuda No. 04, RT 02 RW 08 Kel. Pasir Kuda",
                keperluan = LetterType.SKCK.defaultPurpose,
                isiSurat = LetterType.SKCK.defaultBodyTemplate,
                wilayahHeader = defaultLetterConfig.kopSummaryHeader(),
                tanggalSurat = "20 November 2026",
                modePengajuan = com.example.data.model.LetterSubmissionMode.PENGURUS.label,
                statusPersetujuan = com.example.data.model.LetterApprovalStatus.DISETUJUI.label,
                disetujuiOleh = "Bpk. Ahmad Fauzi",
                kewenanganPenandatangan = com.example.data.model.LetterSignerAuthority.KETUA_RT.label,
                penandatanganNama = "Bpk. Ahmad Fauzi",
                penandatanganJabatan = "Ketua RT 02 RW 08 Kelurahan Pasir Kuda",
                sampleData = true
            ),
            signedAtMillis = 1795161600000L
        ),
        "sample_surat_02" to LetterSignatureHelper.createSignedSnapshot(
            draft = CoverLetter(
                residentId = "sample_warga_05",
                nomorSurat = "002/RT02-RW08/XI/2026",
                jenisSurat = LetterType.DOMISILI.label,
                nik = "3271041509920004",
                nomorKk = "3271041509920003",
                namaWarga = "Rudi Hartono",
                tempatTanggalLahir = "Bandung, 15-09-1992",
                jenisKelamin = JenisKelamin.LAKI_LAKI.label,
                agama = "Islam",
                statusPerkawinan = "Belum Kawin",
                pekerjaan = "Teknisi Jaringan",
                alamat = "Gg. Melati No. 11B (Kontrakan), RT 02 RW 08 Kel. Pasir Kuda",
                keperluan = LetterType.DOMISILI.defaultPurpose,
                isiSurat = LetterType.DOMISILI.defaultBodyTemplate,
                wilayahHeader = defaultLetterConfig.kopSummaryHeader(),
                tanggalSurat = "22 November 2026",
                modePengajuan = com.example.data.model.LetterSubmissionMode.PENGURUS.label,
                statusPersetujuan = com.example.data.model.LetterApprovalStatus.DISETUJUI.label,
                disetujuiOleh = "Bpk. Ahmad Fauzi",
                kewenanganPenandatangan = com.example.data.model.LetterSignerAuthority.KETUA_RT.label,
                penandatanganNama = "Bpk. Ahmad Fauzi",
                penandatanganJabatan = "Ketua RT 02 RW 08 Kelurahan Pasir Kuda",
                sampleData = true
            ),
            signedAtMillis = 1795334400000L
        ),
        "sample_surat_03" to CoverLetter(
            residentId = "sample_warga_02",
            nomorSurat = "003/RT02-RW08/XI/2026",
            jenisSurat = LetterType.USAHA.label,
            nik = "3271044807840002",
            nomorKk = "3271041205800001",
            namaWarga = "Dewi Lestari",
            tempatTanggalLahir = "Bogor, 08-07-1984",
            jenisKelamin = JenisKelamin.PEREMPUAN.label,
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Pedagang Kuliner",
            alamat = "Jl. Pasir Kuda No. 04, RT 02 RW 08 Kel. Pasir Kuda",
            keperluan = "Pengantar keterangan usaha warung sembako & kuliner rumahan untuk pengajuan NIB di Kelurahan.",
            isiSurat = LetterType.USAHA.defaultBodyTemplate,
            wilayahHeader = defaultLetterConfig.kopSummaryHeader(),
            tanggalSurat = "24 November 2026",
            modePengajuan = com.example.data.model.LetterSubmissionMode.ONLINE_WARGA.label,
            statusPersetujuan = com.example.data.model.LetterApprovalStatus.MENUNGGU.label,
            disetujuiOleh = "",
            catatanKetuaRt = "",
            kewenanganPenandatangan = com.example.data.model.LetterSignerAuthority.KETUA_RT.label,
            penandatanganNama = "Bpk. Ahmad Fauzi",
            penandatanganJabatan = "Ketua RT 02 RW 08 Kelurahan Pasir Kuda",
            signedDigital = false,
            sampleData = true
        )
    )

    val defaultDuesConfig: DuesConfig = DuesConfig(
        id = "config",
        tarifBulanan = 50_000L,
        tarifKeamanan = 25_000L,
        tarifKebersihan = 20_000L,
        tarifSosial = 10_000L,
        tarifKegiatan = 30_000L,
        jatuhTempoHari = 10,
        namaBankRekening = "BCA 1234-5678-90 a.n. Bendahara RT 02 RW 08",
        qrisPayloadOrLink = "",
        namaBendahara = "Ibu Rina Kartika",
        namaKetuaRt = "Bpk. Ahmad Fauzi"
    )

    private val sampleMonth: String = FinanceReportHelper.currentBulanTahun()
    private val sampleDate: String = FinanceReportHelper.currentTanggalDdMmYyyy()

    val sampleDues: List<Pair<String, DuesRecord>> = listOf(
        "sample_iuran_01" to DuesRecord(
            householdId = "sample_kk_01",
            nomorKk = "3271041205800001",
            kepalaKeluarga = "Hendra Wijaya",
            nomorRumah = "04",
            bulanTahun = sampleMonth,
            jenisIuran = DuesType.BULANAN.label,
            nominal = 50_000L,
            nominalDibayar = 50_000L,
            statusBayar = DuesPaymentStatus.LUNAS.label,
            tanggalBayar = sampleDate,
            metodeBayar = DuesPaymentMethod.TRANSFER.label,
            verifikasiBendahara = TreasurerVerifyStatus.TERVERIFIKASI.label,
            verifiedBy = "Ibu Rina Kartika",
            catatan = "Pembayaran iuran bulanan paket lengkap.",
            sampleData = true
        ),
        "sample_iuran_02" to DuesRecord(
            householdId = "sample_kk_02",
            nomorKk = "3271042108860002",
            kepalaKeluarga = "Siti Aminah",
            nomorRumah = "09",
            bulanTahun = sampleMonth,
            jenisIuran = DuesType.KEBERSIHAN.label,
            nominal = 20_000L,
            nominalDibayar = 20_000L,
            statusBayar = DuesPaymentStatus.LUNAS.label,
            tanggalBayar = sampleDate,
            metodeBayar = DuesPaymentMethod.TUNAI.label,
            verifikasiBendahara = TreasurerVerifyStatus.MENUNGGU.label,
            catatan = "Menunggu verifikasi bendahara RT.",
            sampleData = true
        ),
        "sample_iuran_03" to DuesRecord(
            householdId = "sample_kk_03",
            nomorKk = "3271040511910003",
            kepalaKeluarga = "Ahmad Fauzi",
            nomorRumah = "12A",
            bulanTahun = sampleMonth,
            jenisIuran = DuesType.KEAMANAN.label,
            nominal = 25_000L,
            nominalDibayar = 15_000L,
            statusBayar = DuesPaymentStatus.SEBAGIAN.label,
            tanggalBayar = sampleDate,
            metodeBayar = DuesPaymentMethod.TUNAI.label,
            verifikasiBendahara = TreasurerVerifyStatus.TERVERIFIKASI.label,
            verifiedBy = "Ibu Rina Kartika",
            catatan = "Cicilan tahap 1 keamanan lingkungan.",
            sampleData = true
        ),
        "sample_iuran_04" to DuesRecord(
            householdId = "sample_kk_04",
            nomorKk = "3271041803950004",
            kepalaKeluarga = "Dian Permatasari",
            nomorRumah = "18",
            bulanTahun = sampleMonth,
            jenisIuran = DuesType.BULANAN.label,
            nominal = 50_000L,
            nominalDibayar = 0L,
            statusBayar = DuesPaymentStatus.BELUM_LUNAS.label,
            verifikasiBendahara = TreasurerVerifyStatus.BELUM.label,
            catatan = "Tagihan iuran bulanan rumah kost No. 18.",
            sampleData = true
        ),
        "sample_iuran_05" to DuesRecord(
            householdId = "sample_kk_05",
            nomorKk = "3271040907780005",
            kepalaKeluarga = "Bambang Sutrisno",
            nomorRumah = "22",
            bulanTahun = sampleMonth,
            jenisIuran = DuesType.KHUSUS_KEGIATAN.label,
            nominal = 30_000L,
            nominalDibayar = 30_000L,
            statusBayar = DuesPaymentStatus.LUNAS.label,
            tanggalBayar = sampleDate,
            metodeBayar = DuesPaymentMethod.TRANSFER.label,
            verifikasiBendahara = TreasurerVerifyStatus.TERVERIFIKASI.label,
            verifiedBy = "Ibu Rina Kartika",
            catatan = "Iuran khusus kerja bakti & fogging sektor 2.",
            sampleData = true
        )
    )

    val sampleCashTransactions: List<Pair<String, CashTransaction>> = listOf(
        "sample_kas_01" to CashTransaction(
            tipe = CashFlowType.PEMASUKAN.label,
            kategori = CashCategory.IURAN_BULANAN_WARGA.label,
            judul = "Penerimaan Iuran Warga Gelombang 1",
            deskripsi = "Setoran iuran bulanan, keamanan & kegiatan warga RT 02 RW 08.",
            nominal = 950_000L,
            tanggalTransaksi = sampleDate,
            bulanTahun = sampleMonth,
            picNama = "Ibu Rina Kartika",
            statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
            disetujuiOleh = "Bpk. Ahmad Fauzi",
            sampleData = true
        ),
        "sample_kas_02" to CashTransaction(
            tipe = CashFlowType.PEMASUKAN.label,
            kategori = CashCategory.SUMBANGAN_WARGA.label,
            judul = "Sumbangan Swadaya Perbaikan Lampu Gang",
            deskripsi = "Donasi sukarela warga untuk penerangan jalan umum sektor 2.",
            nominal = 350_000L,
            tanggalTransaksi = sampleDate,
            bulanTahun = sampleMonth,
            picNama = "Bpk. Hendra Wijaya",
            statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
            disetujuiOleh = "Bpk. Ahmad Fauzi",
            sampleData = true
        ),
        "sample_kas_03" to CashTransaction(
            tipe = CashFlowType.PENGELUARAN.label,
            kategori = CashCategory.KEBERSIHAN.label,
            judul = "Honor Petugas Angkut Sampah & Fogging",
            deskripsi = "Pembayaran jasa kebersihan rutin & bahan solar fogging RT 02.",
            nominal = 420_000L,
            tanggalTransaksi = sampleDate,
            bulanTahun = sampleMonth,
            picNama = "Seksi Kebersihan",
            statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
            disetujuiOleh = "Bpk. Ahmad Fauzi",
            sampleData = true
        ),
        "sample_kas_04" to CashTransaction(
            tipe = CashFlowType.PENGELUARAN.label,
            kategori = CashCategory.KEAMANAN.label,
            judul = "Konsumsi & Perlengkapan Ronda Malam",
            deskripsi = "Pembelian senter pos kamling, baterai, dan logistik piket malam.",
            nominal = 185_000L,
            tanggalTransaksi = sampleDate,
            bulanTahun = sampleMonth,
            picNama = "Seksi Keamanan",
            statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
            disetujuiOleh = "Bpk. Ahmad Fauzi",
            sampleData = true
        ),
        "sample_kas_05" to CashTransaction(
            tipe = CashFlowType.PENGELUARAN.label,
            kategori = CashCategory.PERAWATAN_FASILITAS.label,
            judul = "Pengajuan Perbaikan Pintu Gerbang Pos RW",
            deskripsi = "Menunggu persetujuan Ketua RT sebelum pencairan dana kas.",
            nominal = 275_000L,
            tanggalTransaksi = sampleDate,
            bulanTahun = sampleMonth,
            picNama = "Seksi Sarpras",
            statusPersetujuan = ExpenseApprovalStatus.MENUNGGU.label,
            sampleData = true
        )
    )
}
