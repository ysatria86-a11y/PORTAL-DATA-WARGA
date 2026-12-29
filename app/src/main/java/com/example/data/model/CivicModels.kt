package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class StatusRumah(val label: String) {
    MILIK_SENDIRI("Milik Sendiri"),
    KONTRAK("Kontrak"),
    KOST("Kost");

    companion object {
        fun fromLabel(raw: String?): StatusRumah =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: MILIK_SENDIRI
    }
}

enum class JenisKelamin(val label: String) {
    LAKI_LAKI("Laki-laki"),
    PEREMPUAN("Perempuan");

    companion object {
        fun fromLabel(raw: String?): JenisKelamin {
            val normalized = raw?.trim()?.lowercase() ?: ""
            return when {
                normalized == "p" || normalized == "perempuan" || normalized == "wanita" -> PEREMPUAN
                else -> LAKI_LAKI
            }
        }
    }
}

enum class StatusTinggal(val label: String) {
    TETAP("Tetap"),
    SEMENTARA("Sementara"),
    PINDAH("Pindah");

    companion object {
        fun fromLabel(raw: String?): StatusTinggal =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: TETAP
    }
}

enum class KlasifikasiKategori(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    LANSIA(
        label = "Lansia",
        shortLabel = "Lansia",
        description = "Warga lanjut usia untuk pemantauan kesehatan & Posbindu"
    ),
    BALITA_POSYANDU(
        label = "Balita (Posyandu)",
        shortLabel = "Balita Posyandu",
        description = "Bayi & balita sasaran penimbangan, vitamin, & imunisasi Posyandu"
    ),
    DISABILITAS(
        label = "Penyandang Disabilitas",
        shortLabel = "Disabilitas",
        description = "Warga berkebutuhan khusus untuk layanan aksesibilitas & pendampingan"
    ),
    PENERIMA_BANSOS(
        label = "Penerima Bansos",
        shortLabel = "Bansos",
        description = "Keluarga/warga penerima bantuan sosial pemerintah atau RT"
    )
}

enum class AnnouncementCategory(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    KERJA_BAKTI(
        label = "Kerja Bakti",
        shortLabel = "Kerja Bakti",
        description = "Jadwal gotong royong kebersihan selokan, jalan, & fasilitas RT"
    ),
    RAPAT_RT(
        label = "Rapat RT",
        shortLabel = "Rapat RT",
        description = "Undangan musyawarah warga, koordinasi pengurus, & pembahasan iuran"
    ),
    POSYANDU(
        label = "Posyandu",
        shortLabel = "Posyandu",
        description = "Jadwal timbang balita, vitamin, imunisasi, & Posbindu Lansia"
    ),
    DARURAT(
        label = "Info Darurat",
        shortLabel = "Darurat",
        description = "Peringatan keamanan, pemadaman listrik/air, cuaca ekstrem, & kondisi mendesak"
    ),
    UMUM(
        label = "Pengumuman Umum",
        shortLabel = "Umum",
        description = "Informasi administrasi surat pengantar, iuran, & himbauan lingkungan"
    );

    companion object {
        fun fromLabel(raw: String?): AnnouncementCategory =
            entries.firstOrNull {
                it.label.equals(raw?.trim(), ignoreCase = true) ||
                    it.shortLabel.equals(raw?.trim(), ignoreCase = true)
            } ?: UMUM
    }
}

enum class LetterType(
    val label: String,
    val shortLabel: String,
    val defaultPurpose: String,
    val requiredDocsHint: String,
    val defaultBodyTemplate: String,
    val legacyAliases: List<String> = emptyList()
) {
    KTP(
        label = "Surat Pengantar KTP",
        shortLabel = "KTP",
        defaultPurpose = "Pengantar pengurusan pembuatan baru, perpanjangan, atau pembaruan data e-KTP di Kelurahan / Disdukcapil setempat.",
        requiredDocsHint = "Unggah foto Kartu Keluarga (KK) atau e-KTP lama / bukti lapor hilang (jika hilang).",
        defaultBodyTemplate = "Yang bertanda tangan di bawah ini Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan berdasarkan data kependudukan lingkungan bahwa warga tersebut di bawah ini benar penduduk di wilayah kami dan bermaksud mengurus pengantar pembuatan/pembaruan KTP-el ke Kantor Kelurahan setempat.",
        legacyAliases = listOf("Pengantar KTP", "KTP")
    ),
    KK(
        label = "Surat Pengantar KK",
        shortLabel = "KK",
        defaultPurpose = "Pengantar pengurusan penerbitan baru, penambahan/pengurangan anggota, atau pembaruan Kartu Keluarga (KK) di Kelurahan / Disdukcapil.",
        requiredDocsHint = "Unggah foto Kartu Keluarga (KK) sebelumnya, e-KTP pemohon, dan buku nikah/akta terkait.",
        defaultBodyTemplate = "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan bahwa warga tersebut tercatat dalam pendataan keluarga lingkungan {RT_RW} dan diberikan pengantar tingkat RT untuk pengurusan Kartu Keluarga (KK) pada instansi kelurahan/kependudukan yang berwenang.",
        legacyAliases = listOf("Pengantar KK", "KK")
    ),
    DOMISILI(
        label = "Surat Keterangan Domisili",
        shortLabel = "Domisili",
        defaultPurpose = "Keterangan domisili lingkungan tingkat RT yang menyatakan yang bersangkutan bertempat tinggal di wilayah RT setempat sebagai bahan pengurusan ke Kelurahan.",
        requiredDocsHint = "Unggah foto e-KTP dan Kartu Keluarga (atau surat kontrak/kost bagi warga sementara).",
        defaultBodyTemplate = "Berdasarkan pendataan lingkungan {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, dengan ini kami menerangkan bahwa warga yang identitasnya tercantum di bawah ini benar bertempat tinggal / berdomisili di alamat tersebut untuk keperluan {KEPERLUAN}.",
        legacyAliases = listOf("Surat Domisili", "Domisili")
    ),
    SKTM(
        label = "Surat Keterangan Tidak Mampu",
        shortLabel = "SKTM",
        defaultPurpose = "Pengantar keterangan kondisi sosial ekonomi warga tingkat RT untuk pengajuan keringanan biaya pendidikan, kesehatan, atau bantuan sosial di Kelurahan.",
        requiredDocsHint = "Unggah foto e-KTP, Kartu Keluarga (KK), dan dokumen pendukung permohonan keringanan/beasiswa.",
        defaultBodyTemplate = "Berdasarkan pengamatan dan data sosial kemasyarakatan Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, warga tersebut di bawah ini tergolong keluarga prasejahtera di lingkungan kami dan diberikan surat pengantar tingkat RT untuk verifikasi lebih lanjut oleh Kelurahan/Dinas Sosial.",
        legacyAliases = listOf("SKTM")
    ),
    USAHA(
        label = "Surat Keterangan Usaha",
        shortLabel = "Usaha",
        defaultPurpose = "Pengantar keterangan keberadaan usaha mikro/kecil warga di lingkungan RT untuk pengurusan NIB, perizinan Kelurahan, atau perbankan.",
        requiredDocsHint = "Unggah foto e-KTP, KK, dan foto lokasi/tempat usaha warga di wilayah RT.",
        defaultBodyTemplate = "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan bahwa berdasarkan pengetahuan lingkungan, warga di bawah ini benar memiliki dan menjalankan kegiatan usaha di wilayah {RT_RW}. Surat ini bersifat keterangan lingkungan tingkat RT sebagai pengantar administrasi ke Kelurahan.",
        legacyAliases = listOf("Surat Usaha", "SKU")
    ),
    SKCK(
        label = "Surat Pengantar SKCK",
        shortLabel = "SKCK",
        defaultPurpose = "Pengantar tingkat RT ke Kelurahan sebelum penerbitan Surat Keterangan Catatan Kepolisian (SKCK) oleh Kepolisian RI sesuai kewenangannya.",
        requiredDocsHint = "Unggah foto e-KTP, Kartu Keluarga (KK), dan akta kelahiran/ijazah.",
        defaultBodyTemplate = "Yang bertanda tangan di bawah ini Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, memberikan surat pengantar lingkungan kepada warga di bawah ini untuk mengurus pengantar SKCK ke Kantor Kelurahan dan selanjutnya diproses oleh pihak Kepolisian RI yang berwenang.",
        legacyAliases = listOf("Pengantar SKCK", "SKCK")
    ),
    KELAHIRAN(
        label = "Surat Keterangan Kelahiran",
        shortLabel = "Kelahiran",
        defaultPurpose = "Pengantar pelaporan kelahiran warga baru di lingkungan RT sebagai syarat pengurusan Akta Kelahiran & KK di Kelurahan / Disdukcapil.",
        requiredDocsHint = "Unggah foto Surat Keterangan Lahir dari Bidan/RS, e-KTP orang tua, dan Kartu Keluarga.",
        defaultBodyTemplate = "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan laporan kelahiran di lingkungan {RT_RW} atas keluarga warga tersebut di bawah ini untuk ditindaklanjuti dalam pencatatan sipil Akta Kelahiran di Kelurahan/Disdukcapil.",
        legacyAliases = listOf("Kelahiran")
    ),
    KEMATIAN(
        label = "Surat Keterangan Kematian",
        shortLabel = "Kematian",
        defaultPurpose = "Pengantar pelaporan peristiwa duka/kematian warga di lingkungan RT untuk pengurusan Akta Kematian di Kelurahan / Disdukcapil.",
        requiredDocsHint = "Unggah foto e-KTP/KK almarhum, surat keterangan medis/RS (jika ada), dan KTP pelapor.",
        defaultBodyTemplate = "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menyampaikan surat pengantar laporan kematian warga lingkungan {RT_RW} sebagaimana data di bawah ini untuk keperluan penerbitan surat kematian resmi oleh Kelurahan dan Dinas Kependudukan setempat.",
        legacyAliases = listOf("Kematian")
    ),
    PINDAH(
        label = "Surat Keterangan Pindah",
        shortLabel = "Pindah",
        defaultPurpose = "Pengantar tingkat RT bagi warga yang mengajukan perpindahan domisili (SKPWNI) ke Kelurahan dan Disdukcapil.",
        requiredDocsHint = "Unggah foto e-KTP, Kartu Keluarga asli/fotokopi, dan keterangan alamat tujuan pindah.",
        defaultBodyTemplate = "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan bahwa warga tersebut di bawah ini tercatat di lingkungan {RT_RW} dan mengajukan permohonan pengantar pindah domisili sesuai ketentuan administrasi kependudukan Kelurahan.",
        legacyAliases = listOf("Surat Pindah", "Pindah")
    ),
    BELUM_MENIKAH(
        label = "Surat Keterangan Belum Menikah",
        shortLabel = "Belum Menikah",
        defaultPurpose = "Pengantar keterangan status belum menikah berdasarkan catatan keluarga tingkat RT untuk pengurusan ke Kelurahan / KUA / instansi.",
        requiredDocsHint = "Unggah foto e-KTP pemohon dan Kartu Keluarga (KK) orang tua/keluarga.",
        defaultBodyTemplate = "Berdasarkan data kependudukan keluarga di lingkungan {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, Pengurus RT menerangkan bahwa warga tersebut di bawah ini sepanjang catatan lingkungan berstatus belum pernah menikah, sebagai pengantar ke Kelurahan/KUA setempat.",
        legacyAliases = listOf("Belum Menikah")
    ),
    UMUM(
        label = "Surat Pengantar Umum",
        shortLabel = "Umum",
        defaultPurpose = "Surat pengantar administrasi umum tingkat RT untuk keperluan instansi, sekolah, tempat kerja, atau layanan masyarakat lainnya.",
        requiredDocsHint = "Unggah foto e-KTP atau Kartu Keluarga (KK) serta berkas pendukung keperluan terkait.",
        defaultBodyTemplate = "Yang bertanda tangan di bawah ini Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, memberikan surat pengantar tingkat RT kepada warga tersebut di bawah ini untuk keperluan {KEPERLUAN}.",
        legacyAliases = listOf("Pengantar Umum", "Umum")
    );

    companion object {
        fun fromLabel(raw: String?): LetterType {
            val query = raw?.trim().orEmpty()
            if (query.isEmpty()) return KTP
            return entries.firstOrNull { type ->
                type.label.equals(query, ignoreCase = true) ||
                    type.shortLabel.equals(query, ignoreCase = true) ||
                    type.name.equals(query, ignoreCase = true) ||
                    type.legacyAliases.any { it.equals(query, ignoreCase = true) }
            } ?: KTP
        }
    }
}

enum class LetterSubmissionMode(val label: String, val shortLabel: String) {
    PENGURUS("Pengurus RT", "Pengurus RT"),
    ONLINE_WARGA("Pengajuan Online Warga", "Online Warga");

    companion object {
        fun fromLabel(raw: String?): LetterSubmissionMode =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: PENGURUS
    }
}

enum class LetterApprovalStatus(val label: String, val shortLabel: String) {
    MENUNGGU("Menunggu Persetujuan", "Menunggu ACC"),
    DISETUJUI("Disetujui Ketua RT", "Disetujui Ketua RT"),
    DITOLAK("Ditolak", "Ditolak");

    companion object {
        fun fromLabel(raw: String?): LetterApprovalStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: DISETUJUI
    }
}

enum class LetterSignerAuthority(
    val label: String,
    val scopeNote: String
) {
    KETUA_RT(
        label = "Ketua RT",
        scopeNote = "Kewenangan utama pengesahan surat pengantar/keterangan tingkat RT."
    ),
    SEKRETARIS_AN(
        label = "Sekretaris RT (a.n. Ketua RT)",
        scopeNote = "Penandatanganan administratif atas nama Ketua RT atas mandat pengurus."
    ),
    WAKIL_KETUA_RT(
        label = "Wakil Ketua RT (Plh.)",
        scopeNote = "Pelaksana harian pengesahan RT saat Ketua RT berhalangan sementara."
    );

    fun defaultJabatan(config: LetterTemplateConfig): String = when (this) {
        KETUA_RT -> "Ketua ${config.rtLabel} ${config.rwLabel} ${config.kelurahan}"
        SEKRETARIS_AN -> "a.n. Ketua RT • Sekretaris ${config.rtLabel} ${config.rwLabel}"
        WAKIL_KETUA_RT -> "Plh. Ketua RT • Wakil Ketua ${config.rtLabel} ${config.rwLabel}"
    }

    fun defaultNama(config: LetterTemplateConfig): String = when (this) {
        KETUA_RT -> config.namaKetuaRt.ifBlank { "Ketua ${config.rtLabel}" }
        SEKRETARIS_AN -> config.namaSekretarisRt.ifBlank { "Sekretaris ${config.rtLabel}" }
        WAKIL_KETUA_RT -> config.namaWakilKetuaRt.ifBlank { "Wakil Ketua ${config.rtLabel}" }
    }

    companion object {
        fun fromLabel(raw: String?): LetterSignerAuthority =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: KETUA_RT
    }
}

@Keep
@IgnoreExtraProperties
data class LetterTemplateConfig(
    @DocumentId
    val id: String = "config",
    val userId: String = "",
    val rtLabel: String = "RT 02",
    val rwLabel: String = "RW 08",
    val kelurahan: String = "Kelurahan Pasir Kuda",
    val kecamatan: String = "Kecamatan Bogor Barat",
    val kota: String = "Kota Bogor",
    val provinsi: String = "Jawa Barat",
    val kodeSuratWilayah: String = "RT02-RW08",
    val namaKetuaRt: String = "Bpk. Ahmad Fauzi",
    val namaSekretarisRt: String = "Bpk. Rudi Hartono",
    val namaWakilKetuaRt: String = "Bpk. Hendra Wijaya",
    val catatanKewenangan: String = DEFAULT_AUTHORITY_DISCLAIMER,
    val customTemplates: Map<String, String> = emptyMap(),
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun kopLine1(): String =
        "RUKUN TETANGGA ${rtLabel.replace("RT", "", ignoreCase = true).trim().ifBlank { rtLabel }} / " +
            "RUKUN WARGA ${rwLabel.replace("RW", "", ignoreCase = true).trim().ifBlank { rwLabel }}"

    fun kopLine2(): String =
        "${kelurahan.uppercase()} • ${kecamatan.uppercase()}"

    fun kopLine3(): String =
        listOf(kota.uppercase(), provinsi.uppercase()).filter { it.isNotBlank() }.joinToString(" • ")

    fun kopSummaryHeader(): String =
        "$rtLabel / $rwLabel • ${kelurahan.uppercase()} • ${kecamatan.uppercase()} • ${kota.uppercase()}"

    fun resolveBodyTemplate(type: LetterType): String =
        customTemplates[type.name]?.takeIf { it.isNotBlank() } ?: type.defaultBodyTemplate

    fun renderBody(
        type: LetterType,
        namaWarga: String = "",
        nik: String = "",
        alamat: String = "",
        keperluan: String = "",
        overrideTemplate: String? = null
    ): String {
        val raw = overrideTemplate?.takeIf { it.isNotBlank() } ?: resolveBodyTemplate(type)
        return raw
            .replace("{RT_RW}", "$rtLabel $rwLabel")
            .replace("{KELURAHAN}", kelurahan)
            .replace("{KECAMATAN}", kecamatan)
            .replace("{KOTA}", kota)
            .replace("{PROVINSI}", provinsi)
            .replace("{NAMA}", namaWarga.ifBlank { "warga bersangkutan" })
            .replace("{NIK}", nik.ifBlank { "-" })
            .replace("{ALAMAT}", alamat.ifBlank { "$rtLabel $rwLabel $kelurahan" })
            .replace("{KEPERLUAN}", keperluan.ifBlank { type.defaultPurpose })
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "rtLabel" to rtLabel.trim().ifBlank { "RT 02" }.take(30),
        "rwLabel" to rwLabel.trim().ifBlank { "RW 08" }.take(30),
        "kelurahan" to kelurahan.trim().ifBlank { "Kelurahan Pasir Kuda" }.take(80),
        "kecamatan" to kecamatan.trim().ifBlank { "Kecamatan Bogor Barat" }.take(80),
        "kota" to kota.trim().ifBlank { "Kota Bogor" }.take(80),
        "provinsi" to provinsi.trim().take(80),
        "kodeSuratWilayah" to kodeSuratWilayah.trim().ifBlank { "RT02-RW08" }.take(30),
        "namaKetuaRt" to namaKetuaRt.trim().ifBlank { "Ketua RT" }.take(80),
        "namaSekretarisRt" to namaSekretarisRt.trim().take(80),
        "namaWakilKetuaRt" to namaWakilKetuaRt.trim().take(80),
        "catatanKewenangan" to catatanKewenangan.trim().ifBlank { DEFAULT_AUTHORITY_DISCLAIMER }.take(500),
        "customTemplates" to customTemplates.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .take(20)
            .associate { it.key to it.value.trim().take(1600) },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "rtLabel" to rtLabel.trim().ifBlank { "RT 02" }.take(30),
        "rwLabel" to rwLabel.trim().ifBlank { "RW 08" }.take(30),
        "kelurahan" to kelurahan.trim().ifBlank { "Kelurahan Pasir Kuda" }.take(80),
        "kecamatan" to kecamatan.trim().ifBlank { "Kecamatan Bogor Barat" }.take(80),
        "kota" to kota.trim().ifBlank { "Kota Bogor" }.take(80),
        "provinsi" to provinsi.trim().take(80),
        "kodeSuratWilayah" to kodeSuratWilayah.trim().ifBlank { "RT02-RW08" }.take(30),
        "namaKetuaRt" to namaKetuaRt.trim().ifBlank { "Ketua RT" }.take(80),
        "namaSekretarisRt" to namaSekretarisRt.trim().take(80),
        "namaWakilKetuaRt" to namaWakilKetuaRt.trim().take(80),
        "catatanKewenangan" to catatanKewenangan.trim().ifBlank { DEFAULT_AUTHORITY_DISCLAIMER }.take(500),
        "customTemplates" to customTemplates.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .take(20)
            .associate { it.key to it.value.trim().take(1600) },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        const val DEFAULT_AUTHORITY_DISCLAIMER =
            "Dokumen ini merupakan surat pengantar/keterangan lingkungan tingkat RT sesuai kewenangan pengurus setempat untuk pengurusan lanjutan di Kelurahan/instansi berwenang, dan bukan dokumen resmi yang diterbitkan oleh Disdukcapil, Kepolisian, Kelurahan, atau instansi pemerintah lainnya."
    }
}

enum class AgeGroup(
    val shortRange: String,
    val label: String,
    val minAge: Int,
    val maxAge: Int
) {
    BALITA("0-4", "Balita (0–4 th)", 0, 4),
    ANAK("5-11", "Anak (5–11 th)", 5, 11),
    REMAJA("12-17", "Remaja (12–17 th)", 12, 17),
    DEWASA_MUDA("18-35", "Dewasa Muda (18–35 th)", 18, 35),
    DEWASA("36-59", "Dewasa (36–59 th)", 36, 59),
    LANSIA("60+", "Lansia (60+ th)", 60, 150);

    companion object {
        fun fromAge(age: Int): AgeGroup = when {
            age <= 4 -> BALITA
            age <= 11 -> ANAK
            age <= 17 -> REMAJA
            age <= 35 -> DEWASA_MUDA
            age <= 59 -> DEWASA
            else -> LANSIA
        }
    }
}

data class AgeBucketCount(
    val group: AgeGroup,
    val count: Int = 0,
    val maleCount: Int = 0,
    val femaleCount: Int = 0
)

object ResidentAgeUtils {
    private val DD_MM_YYYY = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$")
    private val YYYY_MM_DD = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$")

    fun parseAgeYears(
        rawTanggalLahir: String,
        referenceCalendar: Calendar = Calendar.getInstance()
    ): Int? {
        val refYear = referenceCalendar.get(Calendar.YEAR)
        val refMonth = referenceCalendar.get(Calendar.MONTH) + 1
        val refDay = referenceCalendar.get(Calendar.DAY_OF_MONTH)
        return parseAgeYears(rawTanggalLahir, refYear, refMonth, refDay)
    }

    fun parseAgeYears(
        rawTanggalLahir: String,
        refYear: Int,
        refMonth: Int,
        refDay: Int
    ): Int? {
        val trimmed = rawTanggalLahir.trim()
        if (trimmed.isEmpty()) return null

        val (day, month, year) = DD_MM_YYYY.matchEntire(trimmed)?.let { match ->
            Triple(
                match.groupValues[1].toIntOrNull() ?: return null,
                match.groupValues[2].toIntOrNull() ?: return null,
                match.groupValues[3].toIntOrNull() ?: return null
            )
        } ?: YYYY_MM_DD.matchEntire(trimmed)?.let { match ->
            Triple(
                match.groupValues[3].toIntOrNull() ?: return null,
                match.groupValues[2].toIntOrNull() ?: return null,
                match.groupValues[1].toIntOrNull() ?: return null
            )
        } ?: return null

        if (year !in 1900..refYear || month !in 1..12 || day !in 1..31) return null

        var age = refYear - year
        if (refMonth < month || (refMonth == month && refDay < day)) {
            age -= 1
        }
        return if (age in 0..130) age else null
    }

    fun calculateDistribution(
        residents: List<Resident>,
        referenceCalendar: Calendar = Calendar.getInstance()
    ): Pair<List<AgeBucketCount>, Int> {
        val totalByGroup = mutableMapOf<AgeGroup, Int>()
        val maleByGroup = mutableMapOf<AgeGroup, Int>()
        val femaleByGroup = mutableMapOf<AgeGroup, Int>()
        var unknownCount = 0

        residents.forEach { resident ->
            val age = parseAgeYears(resident.tanggalLahir, referenceCalendar)
            if (age == null) {
                unknownCount++
            } else {
                val group = AgeGroup.fromAge(age)
                totalByGroup[group] = (totalByGroup[group] ?: 0) + 1
                if (resident.jenisKelaminEnum() == JenisKelamin.LAKI_LAKI) {
                    maleByGroup[group] = (maleByGroup[group] ?: 0) + 1
                } else {
                    femaleByGroup[group] = (femaleByGroup[group] ?: 0) + 1
                }
            }
        }

        val buckets = AgeGroup.entries.map { group ->
            AgeBucketCount(
                group = group,
                count = totalByGroup[group] ?: 0,
                maleCount = maleByGroup[group] ?: 0,
                femaleCount = femaleByGroup[group] ?: 0
            )
        }
        return buckets to unknownCount
    }
}

object WargaOptions {
    val agamaList = listOf("Islam", "Kristen", "Katolik", "Hindu", "Buddha", "Konghucu", "Lainnya")
    val perkawinanList = listOf("Belum Kawin", "Kawin", "Cerai Hidup", "Cerai Mati")
    val hubunganKeluargaList = listOf(
        "Kepala Keluarga",
        "Istri",
        "Anak",
        "Orang Tua",
        "Famili Lain",
        "Penghuni Kost"
    )
    val jenisBansosList = listOf(
        "PKH",
        "BPNT / Sembako",
        "BLT Kemensos / Daerah",
        "Bansos Lansia",
        "BPJS PBI / KIS",
        "PIP / Pendidikan",
        "Lainnya"
    )
}

@Keep
@IgnoreExtraProperties
data class Household(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nomorKk: String = "",
    val kepalaKeluarga: String = "",
    val alamat: String = "",
    val nomorRumah: String = "",
    val statusRumah: String = StatusRumah.MILIK_SENDIRI.label,
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusRumahEnum(): StatusRumah = StatusRumah.fromLabel(statusRumah)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "nomorKk" to nomorKk.trim(),
        "kepalaKeluarga" to kepalaKeluarga.trim(),
        "alamat" to alamat.trim(),
        "nomorRumah" to nomorRumah.trim(),
        "statusRumah" to StatusRumah.fromLabel(statusRumah).label,
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "nomorKk" to nomorKk.trim(),
        "kepalaKeluarga" to kepalaKeluarga.trim(),
        "alamat" to alamat.trim(),
        "nomorRumah" to nomorRumah.trim(),
        "statusRumah" to StatusRumah.fromLabel(statusRumah).label,
        "sampleData" to sampleData,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Resident(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kkId: String = "",
    val nomorKk: String = "",
    val nomorRumah: String = "",
    val nik: String = "",
    val namaLengkap: String = "",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val jenisKelamin: String = JenisKelamin.LAKI_LAKI.label,
    val agama: String = "Islam",
    val statusPerkawinan: String = "Kawin",
    val pekerjaan: String = "",
    val statusDalamKeluarga: String = "Kepala Keluarga",
    val statusTinggal: String = StatusTinggal.TETAP.label,
    val lansia: Boolean = false,
    val balitaPosyandu: Boolean = false,
    val disabilitas: Boolean = false,
    val penerimaBansos: Boolean = false,
    val jenisBansos: String = "",
    val catatanKhusus: String = "",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun jenisKelaminEnum(): JenisKelamin = JenisKelamin.fromLabel(jenisKelamin)
    fun statusTinggalEnum(): StatusTinggal = StatusTinggal.fromLabel(statusTinggal)

    fun hasSpecialClassification(): Boolean =
        lansia || balitaPosyandu || disabilitas || penerimaBansos

    fun matchesKlasifikasi(kategori: KlasifikasiKategori): Boolean = when (kategori) {
        KlasifikasiKategori.LANSIA -> lansia
        KlasifikasiKategori.BALITA_POSYANDU -> balitaPosyandu
        KlasifikasiKategori.DISABILITAS -> disabilitas
        KlasifikasiKategori.PENERIMA_BANSOS -> penerimaBansos
    }

    fun activeKlasifikasiList(): List<KlasifikasiKategori> = buildList {
        if (lansia) add(KlasifikasiKategori.LANSIA)
        if (balitaPosyandu) add(KlasifikasiKategori.BALITA_POSYANDU)
        if (disabilitas) add(KlasifikasiKategori.DISABILITAS)
        if (penerimaBansos) add(KlasifikasiKategori.PENERIMA_BANSOS)
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "kkId" to kkId.trim(),
        "nomorKk" to nomorKk.trim(),
        "nomorRumah" to nomorRumah.trim(),
        "nik" to nik.trim(),
        "namaLengkap" to namaLengkap.trim(),
        "tempatLahir" to tempatLahir.trim(),
        "tanggalLahir" to tanggalLahir.trim(),
        "jenisKelamin" to JenisKelamin.fromLabel(jenisKelamin).label,
        "agama" to agama.trim().ifBlank { "Islam" },
        "statusPerkawinan" to statusPerkawinan.trim().ifBlank { "Belum Kawin" },
        "pekerjaan" to pekerjaan.trim(),
        "statusDalamKeluarga" to statusDalamKeluarga.trim().ifBlank { "Anggota Keluarga" },
        "statusTinggal" to StatusTinggal.fromLabel(statusTinggal).label,
        "lansia" to lansia,
        "balitaPosyandu" to balitaPosyandu,
        "disabilitas" to disabilitas,
        "penerimaBansos" to penerimaBansos,
        "jenisBansos" to if (penerimaBansos) jenisBansos.trim().take(60) else "",
        "catatanKhusus" to catatanKhusus.trim().take(200),
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "kkId" to kkId.trim(),
        "nomorKk" to nomorKk.trim(),
        "nomorRumah" to nomorRumah.trim(),
        "nik" to nik.trim(),
        "namaLengkap" to namaLengkap.trim(),
        "tempatLahir" to tempatLahir.trim(),
        "tanggalLahir" to tanggalLahir.trim(),
        "jenisKelamin" to JenisKelamin.fromLabel(jenisKelamin).label,
        "agama" to agama.trim().ifBlank { "Islam" },
        "statusPerkawinan" to statusPerkawinan.trim().ifBlank { "Belum Kawin" },
        "pekerjaan" to pekerjaan.trim(),
        "statusDalamKeluarga" to statusDalamKeluarga.trim().ifBlank { "Anggota Keluarga" },
        "statusTinggal" to StatusTinggal.fromLabel(statusTinggal).label,
        "lansia" to lansia,
        "balitaPosyandu" to balitaPosyandu,
        "disabilitas" to disabilitas,
        "penerimaBansos" to penerimaBansos,
        "jenisBansos" to if (penerimaBansos) jenisBansos.trim().take(60) else "",
        "catatanKhusus" to catatanKhusus.trim().take(200),
        "sampleData" to sampleData,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val judul: String = "",
    val isi: String = "",
    val kategori: String = AnnouncementCategory.UMUM.label,
    val tanggalAgenda: String = "",
    val waktuAgenda: String = "",
    val lokasi: String = "",
    val penanggungJawab: String = "",
    val pinned: Boolean = false,
    val sampleData: Boolean = false,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun kategoriEnum(): AnnouncementCategory = AnnouncementCategory.fromLabel(kategori)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "judul" to judul.trim().take(120),
        "isi" to isi.trim().take(600),
        "kategori" to AnnouncementCategory.fromLabel(kategori).label,
        "tanggalAgenda" to tanggalAgenda.trim().take(40),
        "waktuAgenda" to waktuAgenda.trim().take(30),
        "lokasi" to lokasi.trim().take(120),
        "penanggungJawab" to penanggungJawab.trim().take(80),
        "pinned" to pinned,
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "judul" to judul.trim().take(120),
        "isi" to isi.trim().take(600),
        "kategori" to AnnouncementCategory.fromLabel(kategori).label,
        "tanggalAgenda" to tanggalAgenda.trim().take(40),
        "waktuAgenda" to waktuAgenda.trim().take(30),
        "lokasi" to lokasi.trim().take(120),
        "penanggungJawab" to penanggungJawab.trim().take(80),
        "pinned" to pinned,
        "sampleData" to sampleData,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toShareText(): String = buildString {
        appendLine("[${kategoriEnum().label.uppercase()}] RT 02 RW 08 Kel. Pasir Kuda")
        appendLine(judul.trim())
        appendLine()
        appendLine(isi.trim())
        if (tanggalAgenda.isNotBlank() || waktuAgenda.isNotBlank()) {
            val jadwal = listOf(tanggalAgenda.trim(), waktuAgenda.trim())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            appendLine("Jadwal: $jadwal")
        }
        if (lokasi.isNotBlank()) {
            appendLine("Lokasi: ${lokasi.trim()}")
        }
        if (penanggungJawab.isNotBlank()) {
            appendLine("Koordinator: ${penanggungJawab.trim()}")
        }
        append("— Pengurus RT 02 RW 08 Pasir Kuda")
    }
}

@Keep
@IgnoreExtraProperties
data class CoverLetter(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val residentId: String = "",
    val nomorSurat: String = "",
    val jenisSurat: String = LetterType.KTP.label,
    val nik: String = "",
    val nomorKk: String = "",
    val namaWarga: String = "",
    val tempatTanggalLahir: String = "",
    val jenisKelamin: String = JenisKelamin.LAKI_LAKI.label,
    val agama: String = "Islam",
    val statusPerkawinan: String = "Belum Kawin",
    val pekerjaan: String = "",
    val alamat: String = "",
    val keperluan: String = "",
    val isiSurat: String = "",
    val wilayahHeader: String = "",
    val tanggalSurat: String = "",
    val modePengajuan: String = LetterSubmissionMode.PENGURUS.label,
    val statusPersetujuan: String = LetterApprovalStatus.DISETUJUI.label,
    val disetujuiOleh: String = "",
    val catatanKetuaRt: String = "",
    val kewenanganPenandatangan: String = LetterSignerAuthority.KETUA_RT.label,
    val penandatanganNama: String = "Bpk. Ahmad Fauzi",
    val penandatanganJabatan: String = "Ketua RT 02 RW 08 Kelurahan Pasir Kuda",
    val lampiranNama: String = "",
    val lampiranBase64: String = "",
    val signedDigital: Boolean = false,
    val signatureCode: String = "",
    val qrPayload: String = "",
    val signedAtMillis: Long = 0L,
    val sampleData: Boolean = false,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun letterTypeEnum(): LetterType = LetterType.fromLabel(jenisSurat)
    fun submissionModeEnum(): LetterSubmissionMode = LetterSubmissionMode.fromLabel(modePengajuan)
    fun approvalStatusEnum(): LetterApprovalStatus = LetterApprovalStatus.fromLabel(statusPersetujuan)
    fun signerAuthorityEnum(): LetterSignerAuthority = LetterSignerAuthority.fromLabel(kewenanganPenandatangan)

    fun hasAttachment(): Boolean = lampiranBase64.isNotBlank()

    fun effectiveBody(config: LetterTemplateConfig = LetterTemplateConfig()): String {
        val raw = isiSurat.trim()
        return if (raw.isNotEmpty()) {
            config.renderBody(
                type = letterTypeEnum(),
                namaWarga = namaWarga,
                nik = nik,
                alamat = alamat,
                keperluan = keperluan,
                overrideTemplate = raw
            )
        } else {
            config.renderBody(
                type = letterTypeEnum(),
                namaWarga = namaWarga,
                nik = nik,
                alamat = alamat,
                keperluan = keperluan
            )
        }
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "residentId" to residentId.trim().take(128),
        "nomorSurat" to nomorSurat.trim().take(60),
        "jenisSurat" to LetterType.fromLabel(jenisSurat).label,
        "nik" to nik.trim().take(20),
        "nomorKk" to nomorKk.trim().take(20),
        "namaWarga" to namaWarga.trim().take(120),
        "tempatTanggalLahir" to tempatTanggalLahir.trim().take(120),
        "jenisKelamin" to jenisKelamin.trim().ifBlank { JenisKelamin.LAKI_LAKI.label }.take(30),
        "agama" to agama.trim().take(40),
        "statusPerkawinan" to statusPerkawinan.trim().take(40),
        "pekerjaan" to pekerjaan.trim().take(80),
        "alamat" to alamat.trim().take(240),
        "keperluan" to keperluan.trim().take(400),
        "isiSurat" to isiSurat.trim().take(1600),
        "wilayahHeader" to wilayahHeader.trim().take(300),
        "tanggalSurat" to tanggalSurat.trim().take(40),
        "modePengajuan" to LetterSubmissionMode.fromLabel(modePengajuan).label,
        "statusPersetujuan" to LetterApprovalStatus.fromLabel(statusPersetujuan).label,
        "disetujuiOleh" to disetujuiOleh.trim().take(80),
        "catatanKetuaRt" to catatanKetuaRt.trim().take(300),
        "kewenanganPenandatangan" to LetterSignerAuthority.fromLabel(kewenanganPenandatangan).label,
        "penandatanganNama" to penandatanganNama.trim().take(80),
        "penandatanganJabatan" to penandatanganJabatan.trim().take(100),
        "lampiranNama" to lampiranNama.trim().take(120),
        "lampiranBase64" to lampiranBase64.take(195_000),
        "signedDigital" to signedDigital,
        "signatureCode" to signatureCode.trim().take(80),
        "qrPayload" to qrPayload.trim().take(500),
        "signedAtMillis" to signedAtMillis.coerceAtLeast(0L),
        "sampleData" to sampleData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "residentId" to residentId.trim().take(128),
        "nomorSurat" to nomorSurat.trim().take(60),
        "jenisSurat" to LetterType.fromLabel(jenisSurat).label,
        "nik" to nik.trim().take(20),
        "nomorKk" to nomorKk.trim().take(20),
        "namaWarga" to namaWarga.trim().take(120),
        "tempatTanggalLahir" to tempatTanggalLahir.trim().take(120),
        "jenisKelamin" to jenisKelamin.trim().ifBlank { JenisKelamin.LAKI_LAKI.label }.take(30),
        "agama" to agama.trim().take(40),
        "statusPerkawinan" to statusPerkawinan.trim().take(40),
        "pekerjaan" to pekerjaan.trim().take(80),
        "alamat" to alamat.trim().take(240),
        "keperluan" to keperluan.trim().take(400),
        "isiSurat" to isiSurat.trim().take(1600),
        "wilayahHeader" to wilayahHeader.trim().take(300),
        "tanggalSurat" to tanggalSurat.trim().take(40),
        "modePengajuan" to LetterSubmissionMode.fromLabel(modePengajuan).label,
        "statusPersetujuan" to LetterApprovalStatus.fromLabel(statusPersetujuan).label,
        "disetujuiOleh" to disetujuiOleh.trim().take(80),
        "catatanKetuaRt" to catatanKetuaRt.trim().take(300),
        "kewenanganPenandatangan" to LetterSignerAuthority.fromLabel(kewenanganPenandatangan).label,
        "penandatanganNama" to penandatanganNama.trim().take(80),
        "penandatanganJabatan" to penandatanganJabatan.trim().take(100),
        "lampiranNama" to lampiranNama.trim().take(120),
        "lampiranBase64" to lampiranBase64.take(195_000),
        "signedDigital" to signedDigital,
        "signatureCode" to signatureCode.trim().take(80),
        "qrPayload" to qrPayload.trim().take(500),
        "signedAtMillis" to signedAtMillis.coerceAtLeast(0L),
        "sampleData" to sampleData,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toShareText(config: LetterTemplateConfig = LetterTemplateConfig()): String = buildString {
        appendLine(letterTypeEnum().label.uppercase())
        appendLine(wilayahHeader.ifBlank { config.kopSummaryHeader() })
        appendLine("Nomor Surat: $nomorSurat")
        appendLine("Tanggal: $tanggalSurat")
        appendLine("Kanal Pengajuan: ${submissionModeEnum().label}")
        appendLine()
        appendLine(effectiveBody(config))
        appendLine()
        appendLine("Data Warga:")
        appendLine("- Nama: $namaWarga")
        appendLine("- NIK: $nik")
        if (nomorKk.isNotBlank()) appendLine("- No. KK: $nomorKk")
        if (tempatTanggalLahir.isNotBlank()) appendLine("- TTL: $tempatTanggalLahir")
        appendLine("- Alamat: $alamat")
        appendLine("- Keperluan: $keperluan")
        appendLine()
        appendLine("Status Persetujuan Ketua RT: ${approvalStatusEnum().label}")
        if (signedDigital && signatureCode.isNotBlank() && approvalStatusEnum() == LetterApprovalStatus.DISETUJUI) {
            appendLine("Status TTD: DISAHKAN SECARA DIGITAL (QR TERVERIFIKASI)")
            appendLine("Kode Pengesahan: $signatureCode")
            appendLine("Penandatangan (${signerAuthorityEnum().label}): $penandatanganNama ($penandatanganJabatan)")
        } else {
            appendLine("Status TTD: Menunggu persetujuan & pengesahan QR Ketua RT")
        }
        appendLine()
        append("Catatan Kewenangan: ${config.catatanKewenangan}")
    }
}

object LetterSignatureHelper {
    private val ROMAN_MONTHS = arrayOf(
        "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"
    )

    fun formatIndonesianDate(millis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        return formatter.format(Date(millis))
    }

    fun generateNextLetterNumber(
        existingLetters: List<CoverLetter>,
        calendar: Calendar = Calendar.getInstance(),
        kodeSuratWilayah: String = "RT02-RW08"
    ): String {
        val monthIdx = calendar.get(Calendar.MONTH).coerceIn(0, 11)
        val year = calendar.get(Calendar.YEAR)
        val cleanKode = kodeSuratWilayah.trim().ifBlank { "RT02-RW08" }
        val suffix = "/$cleanKode/${ROMAN_MONTHS[monthIdx]}/$year"
        val maxSeq = existingLetters
            .mapNotNull { letter ->
                val prefix = letter.nomorSurat.substringBefore('/').trim()
                prefix.toIntOrNull()
            }
            .maxOrNull() ?: 0
        val nextSeq = (maxSeq + 1).toString().padStart(3, '0')
        return "$nextSeq$suffix"
    }

    fun buildSignatureCode(
        nomorSurat: String,
        nik: String,
        jenisSurat: String,
        penandatanganNama: String,
        signedAtMillis: Long
    ): String {
        val seed = "${nomorSurat.trim()}|${nik.trim()}|${jenisSurat.trim()}|${penandatanganNama.trim()}|$signedAtMillis"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val hex = digest.take(6).joinToString("") { "%02X".format(it) }
        return "RT02-${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}"
    }

    fun buildQrPayload(
        nomorSurat: String,
        jenisSurat: String,
        namaWarga: String,
        nik: String,
        signatureCode: String,
        penandatanganNama: String,
        tanggalSurat: String
    ): String {
        val cleanName = namaWarga.trim().take(48)
        val cleanJenis = LetterType.fromLabel(jenisSurat).shortLabel
        return "RT02RW08|SAH|NO:${nomorSurat.trim()}|JENIS:$cleanJenis|NAMA:$cleanName|NIK:${nik.trim()}|KODE:${signatureCode.trim()}|TTD:${penandatanganNama.trim().take(40)}|TGL:${tanggalSurat.trim()}"
            .take(500)
    }

    fun createSignedSnapshot(
        draft: CoverLetter,
        signedAtMillis: Long = System.currentTimeMillis()
    ): CoverLetter {
        val code = buildSignatureCode(
            nomorSurat = draft.nomorSurat,
            nik = draft.nik,
            jenisSurat = draft.jenisSurat,
            penandatanganNama = draft.penandatanganNama,
            signedAtMillis = signedAtMillis
        )
        val payload = buildQrPayload(
            nomorSurat = draft.nomorSurat,
            jenisSurat = draft.jenisSurat,
            namaWarga = draft.namaWarga,
            nik = draft.nik,
            signatureCode = code,
            penandatanganNama = draft.penandatanganNama,
            tanggalSurat = draft.tanggalSurat
        )
        return draft.copy(
            statusPersetujuan = LetterApprovalStatus.DISETUJUI.label,
            disetujuiOleh = draft.disetujuiOleh.ifBlank { draft.penandatanganNama },
            signedDigital = true,
            signatureCode = code,
            qrPayload = payload,
            signedAtMillis = signedAtMillis
        )
    }

    fun verifyLetter(letters: List<CoverLetter>, rawQuery: String): CoverLetter? {
        val normalized = rawQuery.trim()
        if (normalized.isEmpty()) return null
        val extractedCode = Regex("KODE:([A-Za-z0-9\\-]+)")
            .find(normalized)
            ?.groupValues
            ?.getOrNull(1)
            ?: normalized

        return letters.firstOrNull { letter ->
            letter.signedDigital &&
                letter.approvalStatusEnum() != LetterApprovalStatus.DITOLAK &&
                (
                    letter.signatureCode.equals(extractedCode, ignoreCase = true) ||
                        letter.nomorSurat.equals(normalized, ignoreCase = true) ||
                        letter.qrPayload.equals(normalized, ignoreCase = true)
                    )
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardSummary(
    val totalKk: Int = 0,
    val totalWarga: Int = 0,
    val totalLakiLaki: Int = 0,
    val totalPerempuan: Int = 0,
    val totalPendatangKontrak: Int = 0,
    val wargaTetap: Int = 0,
    val wargaSementara: Int = 0,
    val wargaPindah: Int = 0,
    val kkMilikSendiri: Int = 0,
    val kkKontrak: Int = 0,
    val kkKost: Int = 0,
    val totalLansia: Int = 0,
    val totalBalitaPosyandu: Int = 0,
    val totalDisabilitas: Int = 0,
    val totalPenerimaBansos: Int = 0,
    val totalWargaPrioritas: Int = 0,
    val totalPengumuman: Int = 0,
    val totalDarurat: Int = 0,
    val latestAnnouncements: List<Announcement> = emptyList(),
    val totalSurat: Int = 0,
    val totalSuratDisahkan: Int = 0,
    val totalSuratMenungguAcc: Int = 0,
    val latestLetters: List<CoverLetter> = emptyList(),
    val saldoKasRt: Long = 0L,
    val pemasukanBulanIni: Long = 0L,
    val pengeluaranBulanIni: Long = 0L,
    val pendingExpenseApprovalCount: Int = 0,
    val iuranLunasCount: Int = 0,
    val iuranTotalCount: Int = 0,
    val totalTunggakanIuran: Long = 0L,
    val pendingDuesVerifyCount: Int = 0,
    val latestCashTransactions: List<CashTransaction> = emptyList(),
    val ageDistribution: List<AgeBucketCount> = AgeGroup.entries.map { AgeBucketCount(it) },
    val unknownAgeCount: Int = 0,
    val sampleRecordCount: Int = 0,
    val lastUpdatedMillis: Long = 0L
) {
    val malePercentage: Int
        get() = if (totalWarga > 0) (totalLakiLaki * 100) / totalWarga else 0

    val femalePercentage: Int
        get() = if (totalWarga > 0) 100 - malePercentage else 0

    val totalResidentsWithAge: Int
        get() = ageDistribution.sumOf { it.count }
}

data class CsvImportSummary(
    val importedResidents: Int,
    val createdHouseholds: Int,
    val skippedRows: Int
)
