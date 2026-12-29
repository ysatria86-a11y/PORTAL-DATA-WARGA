package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CashFlowType(val label: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran");

    companion object {
        fun fromLabel(raw: String?): CashFlowType =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: PEMASUKAN
    }
}

enum class CashCategory(
    val label: String,
    val flowType: CashFlowType
) {
    IURAN_BULANAN_WARGA("Iuran Bulanan Warga", CashFlowType.PEMASUKAN),
    SUMBANGAN_WARGA("Sumbangan Warga", CashFlowType.PEMASUKAN),
    DANA_KEGIATAN("Dana Kegiatan", CashFlowType.PEMASUKAN),
    BANTUAN_DONASI("Bantuan atau Donasi", CashFlowType.PEMASUKAN),
    PEMASUKAN_LAINNYA("Pemasukan Lainnya", CashFlowType.PEMASUKAN),

    KEBERSIHAN("Kebersihan", CashFlowType.PENGELUARAN),
    KEAMANAN("Keamanan", CashFlowType.PENGELUARAN),
    PERAWATAN_FASILITAS("Perawatan Fasilitas", CashFlowType.PENGELUARAN),
    KEGIATAN_SOSIAL("Kegiatan Sosial", CashFlowType.PENGELUARAN),
    OPERASIONAL_RT("Operasional RT", CashFlowType.PENGELUARAN),
    PENGELUARAN_LAINNYA("Pengeluaran Lainnya", CashFlowType.PENGELUARAN);

    companion object {
        fun forFlowType(type: CashFlowType): List<CashCategory> =
            entries.filter { it.flowType == type }

        fun fromLabel(raw: String?, fallbackType: CashFlowType = CashFlowType.PEMASUKAN): CashCategory =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) }
                ?: if (fallbackType == CashFlowType.PEMASUKAN) PEMASUKAN_LAINNYA else PENGELUARAN_LAINNYA
    }
}

enum class ExpenseApprovalStatus(val label: String, val shortLabel: String) {
    MENUNGGU("Menunggu Persetujuan", "Menunggu ACC"),
    DISETUJUI("Disetujui Ketua RT", "Disetujui Ketua RT"),
    DITOLAK("Ditolak", "Ditolak");

    companion object {
        fun fromLabel(raw: String?): ExpenseApprovalStatus =
            entries.firstOrNull {
                it.label.equals(raw?.trim(), ignoreCase = true) ||
                    it.shortLabel.equals(raw?.trim(), ignoreCase = true)
            } ?: DISETUJUI
    }
}

enum class DuesType(
    val code: String,
    val label: String,
    val shortLabel: String,
    val defaultAmount: Long
) {
    BULANAN("bulanan", "Iuran Bulanan", "Bulanan", 50_000L),
    KEAMANAN("keamanan", "Iuran Keamanan", "Keamanan", 25_000L),
    KEBERSIHAN("kebersihan", "Iuran Kebersihan", "Kebersihan", 20_000L),
    SOSIAL("sosial", "Iuran Sosial", "Sosial", 10_000L),
    KHUSUS_KEGIATAN("kegiatan", "Iuran Khusus Kegiatan", "Kegiatan", 30_000L);

    companion object {
        fun fromLabel(raw: String?): DuesType =
            entries.firstOrNull {
                it.label.equals(raw?.trim(), ignoreCase = true) ||
                    it.shortLabel.equals(raw?.trim(), ignoreCase = true)
            } ?: BULANAN
    }
}

enum class DuesPaymentStatus(val label: String) {
    BELUM_LUNAS("Belum Lunas"),
    SEBAGIAN("Sebagian"),
    LUNAS("Lunas");

    companion object {
        fun fromLabel(raw: String?): DuesPaymentStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: BELUM_LUNAS
    }
}

enum class TreasurerVerifyStatus(val label: String, val shortLabel: String) {
    BELUM("Belum Diverifikasi", "Belum Dicek"),
    MENUNGGU("Menunggu Verifikasi", "Menunggu Cek"),
    TERVERIFIKASI("Terverifikasi Bendahara", "Sah Bendahara"),
    DITOLAK("Ditolak", "Ditolak");

    companion object {
        fun fromLabel(raw: String?): TreasurerVerifyStatus =
            entries.firstOrNull {
                it.label.equals(raw?.trim(), ignoreCase = true) ||
                    it.shortLabel.equals(raw?.trim(), ignoreCase = true)
            } ?: BELUM
    }
}

enum class DuesPaymentMethod(val label: String) {
    TUNAI("Tunai"),
    TRANSFER("Transfer Bank"),
    QRIS("QRIS / Gateway");

    companion object {
        fun fromLabel(raw: String?): DuesPaymentMethod =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: TUNAI
    }
}

enum class ReportPeriodType(val label: String) {
    HARIAN("Harian"),
    BULANAN("Bulanan"),
    TAHUNAN("Tahunan"),
    SEMUA("Semua")
}

@Keep
@IgnoreExtraProperties
data class DuesConfig(
    @DocumentId
    val id: String = "config",
    val userId: String = "",
    val tarifBulanan: Long = 50_000L,
    val tarifKeamanan: Long = 25_000L,
    val tarifKebersihan: Long = 20_000L,
    val tarifSosial: Long = 10_000L,
    val tarifKegiatan: Long = 30_000L,
    val jatuhTempoHari: Int = 10,
    val namaBankRekening: String = "BCA 1234-5678-90 a.n. Bendahara RT 02 RW 08",
    val qrisPayloadOrLink: String = "",
    val namaBendahara: String = "Bendahara RT 02",
    val namaKetuaRt: String = "Ketua RT 02 RW 08",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tarifFor(type: DuesType): Long = when (type) {
        DuesType.BULANAN -> tarifBulanan
        DuesType.KEAMANAN -> tarifKeamanan
        DuesType.KEBERSIHAN -> tarifKebersihan
        DuesType.SOSIAL -> tarifSosial
        DuesType.KHUSUS_KEGIATAN -> tarifKegiatan
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "tarifBulanan" to tarifBulanan.coerceIn(0L, 50_000_000L),
        "tarifKeamanan" to tarifKeamanan.coerceIn(0L, 50_000_000L),
        "tarifKebersihan" to tarifKebersihan.coerceIn(0L, 50_000_000L),
        "tarifSosial" to tarifSosial.coerceIn(0L, 50_000_000L),
        "tarifKegiatan" to tarifKegiatan.coerceIn(0L, 50_000_000L),
        "jatuhTempoHari" to jatuhTempoHari.coerceIn(1, 28),
        "namaBankRekening" to namaBankRekening.trim().take(120),
        "qrisPayloadOrLink" to qrisPayloadOrLink.trim().take(500),
        "namaBendahara" to namaBendahara.trim().ifBlank { "Bendahara RT 02" }.take(80),
        "namaKetuaRt" to namaKetuaRt.trim().ifBlank { "Ketua RT 02 RW 08" }.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "tarifBulanan" to tarifBulanan.coerceIn(0L, 50_000_000L),
        "tarifKeamanan" to tarifKeamanan.coerceIn(0L, 50_000_000L),
        "tarifKebersihan" to tarifKebersihan.coerceIn(0L, 50_000_000L),
        "tarifSosial" to tarifSosial.coerceIn(0L, 50_000_000L),
        "tarifKegiatan" to tarifKegiatan.coerceIn(0L, 50_000_000L),
        "jatuhTempoHari" to jatuhTempoHari.coerceIn(1, 28),
        "namaBankRekening" to namaBankRekening.trim().take(120),
        "qrisPayloadOrLink" to qrisPayloadOrLink.trim().take(500),
        "namaBendahara" to namaBendahara.trim().ifBlank { "Bendahara RT 02" }.take(80),
        "namaKetuaRt" to namaKetuaRt.trim().ifBlank { "Ketua RT 02 RW 08" }.take(80),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DuesRecord(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val householdId: String = "",
    val nomorKk: String = "",
    val kepalaKeluarga: String = "",
    val nomorRumah: String = "",
    val bulanTahun: String = FinanceReportHelper.currentBulanTahun(),
    val jenisIuran: String = DuesType.BULANAN.label,
    val nominal: Long = 50_000L,
    val nominalDibayar: Long = 0L,
    val statusBayar: String = DuesPaymentStatus.BELUM_LUNAS.label,
    val tanggalBayar: String = "",
    val metodeBayar: String = "",
    val verifikasiBendahara: String = TreasurerVerifyStatus.BELUM.label,
    val verifiedBy: String = "",
    val buktiTransferNama: String = "",
    val buktiTransferBase64: String = "",
    val catatan: String = "",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun jenisIuranEnum(): DuesType = DuesType.fromLabel(jenisIuran)
    fun statusBayarEnum(): DuesPaymentStatus = DuesPaymentStatus.fromLabel(statusBayar)
    fun verifikasiEnum(): TreasurerVerifyStatus = TreasurerVerifyStatus.fromLabel(verifikasiBendahara)

    fun sisaTagihan(): Long = (nominal - nominalDibayar).coerceAtLeast(0L)

    fun progressFraction(): Float =
        if (nominal <= 0L) 1f else (nominalDibayar.toFloat() / nominal.toFloat()).coerceIn(0f, 1f)

    fun hasTransferProof(): Boolean = buktiTransferBase64.isNotBlank()

    fun toWhatsAppReminderText(config: DuesConfig): String = buildString {
        val bulanLabel = FinanceReportHelper.formatBulanLabel(bulanTahun)
        appendLine("Assalamu'alaikum / Selamat sejahtera Bpk/Ibu *$kepalaKeluarga* (No. Rumah $nomorRumah),")
        appendLine()
        appendLine("Pengingat ramah administrasi *${jenisIuranEnum().label}* RT 02 RW 08 Kel. Pasir Kuda periode *$bulanLabel*:")
        appendLine("• Total Tagihan: *${FinanceReportHelper.formatRupiah(nominal)}*")
        if (nominalDibayar > 0L) {
            appendLine("• Sudah Dibayar: ${FinanceReportHelper.formatRupiah(nominalDibayar)}")
        }
        appendLine("• Sisa Tagihan: *${FinanceReportHelper.formatRupiah(sisaTagihan())}*")
        appendLine("• Jatuh Tempo: Tanggal ${config.jatuhTempoHari} setiap bulan")
        appendLine()
        if (config.namaBankRekening.isNotBlank()) {
            appendLine("Pembayaran dapat dilakukan tunai ke ${config.namaBendahara} atau transfer ke:")
            appendLine("${config.namaBankRekening}")
        }
        if (config.qrisPayloadOrLink.startsWith("http", ignoreCase = true)) {
            appendLine("Tautan Pembayaran: ${config.qrisPayloadOrLink}")
        }
        appendLine()
        append("Terima kasih atas partisipasi menjaga lingkungan RT 02 RW 08.")
    }

    fun toReceiptShareText(config: DuesConfig): String = buildString {
        val bulanLabel = FinanceReportHelper.formatBulanLabel(bulanTahun)
        appendLine("KUITANSI PEMBAYARAN IURAN WARGA")
        appendLine("RT 02 RW 08 Kel. Pasir Kuda, Kec. Bogor Barat")
        appendLine("-----------------------------------")
        appendLine("Kepala Keluarga : $kepalaKeluarga (No. Rumah $nomorRumah)")
        appendLine("No. KK          : $nomorKk")
        appendLine("Jenis Iuran     : ${jenisIuranEnum().label}")
        appendLine("Periode         : $bulanLabel")
        appendLine("Total Tagihan   : ${FinanceReportHelper.formatRupiah(nominal)}")
        appendLine("Jumlah Dibayar  : ${FinanceReportHelper.formatRupiah(nominalDibayar)}")
        appendLine("Sisa Tagihan    : ${FinanceReportHelper.formatRupiah(sisaTagihan())}")
        appendLine("Status          : ${statusBayarEnum().label}")
        if (tanggalBayar.isNotBlank()) appendLine("Tanggal Bayar   : $tanggalBayar")
        if (metodeBayar.isNotBlank()) appendLine("Metode          : $metodeBayar")
        appendLine("Verifikasi      : ${verifikasiEnum().label}${if (verifiedBy.isNotBlank()) " ($verifiedBy)" else ""}")
        append("Bendahara       : ${config.namaBendahara}")
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val safeNominal = nominal.coerceIn(0L, 100_000_000L)
        val safePaid = nominalDibayar.coerceIn(0L, 100_000_000L)
        val resolvedStatus = resolveStatus(safeNominal, safePaid, statusBayarEnum())
        return mapOf(
            "userId" to ownerUid,
            "householdId" to householdId.trim().take(128),
            "nomorKk" to nomorKk.trim().take(30),
            "kepalaKeluarga" to kepalaKeluarga.trim().take(120),
            "nomorRumah" to nomorRumah.trim().take(40),
            "bulanTahun" to normalizeBulanTahun(bulanTahun),
            "jenisIuran" to jenisIuranEnum().label,
            "nominal" to safeNominal,
            "nominalDibayar" to safePaid,
            "statusBayar" to resolvedStatus.label,
            "tanggalBayar" to tanggalBayar.trim().take(30),
            "metodeBayar" to metodeBayar.trim().take(40),
            "verifikasiBendahara" to verifikasiEnum().label,
            "verifiedBy" to verifiedBy.trim().take(80),
            "buktiTransferNama" to buktiTransferNama.trim().take(120),
            "buktiTransferBase64" to buktiTransferBase64.take(200_000),
            "catatan" to catatan.trim().take(200),
            "sampleData" to sampleData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val safeNominal = nominal.coerceIn(0L, 100_000_000L)
        val safePaid = nominalDibayar.coerceIn(0L, 100_000_000L)
        val resolvedStatus = resolveStatus(safeNominal, safePaid, statusBayarEnum())
        return mapOf(
            "householdId" to householdId.trim().take(128),
            "nomorKk" to nomorKk.trim().take(30),
            "kepalaKeluarga" to kepalaKeluarga.trim().take(120),
            "nomorRumah" to nomorRumah.trim().take(40),
            "bulanTahun" to normalizeBulanTahun(bulanTahun),
            "jenisIuran" to jenisIuranEnum().label,
            "nominal" to safeNominal,
            "nominalDibayar" to safePaid,
            "statusBayar" to resolvedStatus.label,
            "tanggalBayar" to tanggalBayar.trim().take(30),
            "metodeBayar" to metodeBayar.trim().take(40),
            "verifikasiBendahara" to verifikasiEnum().label,
            "verifiedBy" to verifiedBy.trim().take(80),
            "buktiTransferNama" to buktiTransferNama.trim().take(120),
            "buktiTransferBase64" to buktiTransferBase64.take(200_000),
            "catatan" to catatan.trim().take(200),
            "sampleData" to sampleData,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        fun resolveStatus(nominal: Long, paid: Long, fallback: DuesPaymentStatus): DuesPaymentStatus = when {
            nominal > 0L && paid >= nominal -> DuesPaymentStatus.LUNAS
            paid > 0L -> DuesPaymentStatus.SEBAGIAN
            nominal == 0L -> fallback
            else -> DuesPaymentStatus.BELUM_LUNAS
        }

        private fun normalizeBulanTahun(raw: String): String =
            if (Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(raw.trim())) {
                raw.trim()
            } else {
                FinanceReportHelper.currentBulanTahun()
            }
    }
}

@Keep
@IgnoreExtraProperties
data class CashTransaction(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val tipe: String = CashFlowType.PEMASUKAN.label,
    val kategori: String = CashCategory.IURAN_BULANAN_WARGA.label,
    val judul: String = "",
    val deskripsi: String = "",
    val nominal: Long = 0L,
    val tanggalTransaksi: String = FinanceReportHelper.currentTanggalDdMmYyyy(),
    val bulanTahun: String = FinanceReportHelper.currentBulanTahun(),
    val picNama: String = "",
    val terkaitKkId: String = "",
    val terkaitDuesId: String = "",
    val statusPersetujuan: String = ExpenseApprovalStatus.DISETUJUI.label,
    val disetujuiOleh: String = "",
    val buktiFotoNama: String = "",
    val buktiFotoBase64: String = "",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tipeEnum(): CashFlowType = CashFlowType.fromLabel(tipe)
    fun kategoriEnum(): CashCategory = CashCategory.fromLabel(kategori, tipeEnum())
    fun persetujuanEnum(): ExpenseApprovalStatus = ExpenseApprovalStatus.fromLabel(statusPersetujuan)

    fun hasPhotoProof(): Boolean = buktiFotoBase64.isNotBlank()

    fun isEffectiveInBalance(): Boolean =
        tipeEnum() == CashFlowType.PEMASUKAN || persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI

    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val typeEnum = tipeEnum()
        val catEnum = kategoriEnum()
        val resolvedBulan = FinanceReportHelper.extractBulanTahunFromDate(tanggalTransaksi)
            .takeIf { Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(it) }
            ?: if (Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(bulanTahun.trim())) bulanTahun.trim()
            else FinanceReportHelper.currentBulanTahun()

        return mapOf(
            "userId" to ownerUid,
            "tipe" to typeEnum.label,
            "kategori" to catEnum.label,
            "judul" to judul.trim().take(120),
            "deskripsi" to deskripsi.trim().take(400),
            "nominal" to nominal.coerceIn(1L, 500_000_000L),
            "tanggalTransaksi" to tanggalTransaksi.trim().ifBlank { FinanceReportHelper.currentTanggalDdMmYyyy() }.take(30),
            "bulanTahun" to resolvedBulan,
            "picNama" to picNama.trim().take(80),
            "terkaitKkId" to terkaitKkId.trim().take(128),
            "terkaitDuesId" to terkaitDuesId.trim().take(128),
            "statusPersetujuan" to persetujuanEnum().label,
            "disetujuiOleh" to disetujuiOleh.trim().take(80),
            "buktiFotoNama" to buktiFotoNama.trim().take(120),
            "buktiFotoBase64" to buktiFotoBase64.take(200_000),
            "sampleData" to sampleData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val typeEnum = tipeEnum()
        val catEnum = kategoriEnum()
        val resolvedBulan = FinanceReportHelper.extractBulanTahunFromDate(tanggalTransaksi)
            .takeIf { Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(it) }
            ?: if (Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(bulanTahun.trim())) bulanTahun.trim()
            else FinanceReportHelper.currentBulanTahun()

        return mapOf(
            "tipe" to typeEnum.label,
            "kategori" to catEnum.label,
            "judul" to judul.trim().take(120),
            "deskripsi" to deskripsi.trim().take(400),
            "nominal" to nominal.coerceIn(1L, 500_000_000L),
            "tanggalTransaksi" to tanggalTransaksi.trim().ifBlank { FinanceReportHelper.currentTanggalDdMmYyyy() }.take(30),
            "bulanTahun" to resolvedBulan,
            "picNama" to picNama.trim().take(80),
            "terkaitKkId" to terkaitKkId.trim().take(128),
            "terkaitDuesId" to terkaitDuesId.trim().take(128),
            "statusPersetujuan" to persetujuanEnum().label,
            "disetujuiOleh" to disetujuiOleh.trim().take(80),
            "buktiFotoNama" to buktiFotoNama.trim().take(120),
            "buktiFotoBase64" to buktiFotoBase64.take(200_000),
            "sampleData" to sampleData,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

data class CategoryBreakdownItem(
    val category: String,
    val total: Long,
    val count: Int
)

data class CashFlowChartPoint(
    val label: String,
    val pemasukan: Long,
    val pengeluaran: Long
)

data class KkArrearsSummary(
    val householdId: String,
    val nomorKk: String,
    val kepalaKeluarga: String,
    val nomorRumah: String,
    val unpaidBillsCount: Int,
    val totalArrearsNominal: Long,
    val monthsList: List<String>
)

data class FinancePeriodReport(
    val periodLabel: String,
    val saldoKasKeseluruhan: Long,
    val saldoAwalPeriode: Long,
    val totalPemasukan: Long,
    val totalPengeluaranDisetujui: Long,
    val totalPengeluaranMenunggu: Long,
    val surplusDefisit: Long,
    val saldoAkhirPeriode: Long,
    val incomeByCategory: List<CategoryBreakdownItem>,
    val expenseByCategory: List<CategoryBreakdownItem>,
    val chartPoints: List<CashFlowChartPoint>,
    val duesTotalBills: Int,
    val duesLunasCount: Int,
    val duesSebagianCount: Int,
    val duesBelumLunasCount: Int,
    val duesPendingVerifyCount: Int,
    val duesTargetNominal: Long,
    val duesCollectedNominal: Long,
    val duesArrearsNominal: Long,
    val arrearsByKk: List<KkArrearsSummary>
) {
    val collectionPercentage: Int
        get() = if (duesTargetNominal > 0L) {
            ((duesCollectedNominal * 100L) / duesTargetNominal).toInt().coerceIn(0, 100)
        } else 0

    fun toShareableTransparencyText(config: DuesConfig): String = buildString {
        appendLine("LAPORAN KEUANGAN TRANSPARANSI WARGA")
        appendLine("RT 02 RW 08 Kel. Pasir Kuda, Kec. Bogor Barat")
        appendLine("Periode: $periodLabel")
        appendLine("======================================")
        appendLine("Saldo Awal Periode     : ${FinanceReportHelper.formatRupiah(saldoAwalPeriode)}")
        appendLine("Total Pemasukan (+)    : ${FinanceReportHelper.formatRupiah(totalPemasukan)}")
        appendLine("Pengeluaran Sah (-)    : ${FinanceReportHelper.formatRupiah(totalPengeluaranDisetujui)}")
        appendLine("Surplus / Defisit      : ${FinanceReportHelper.formatRupiah(surplusDefisit)}")
        appendLine("SALDO AKHIR KAS RT     : ${FinanceReportHelper.formatRupiah(saldoAkhirPeriode)}")
        if (totalPengeluaranMenunggu > 0L) {
            appendLine("Menunggu ACC Ketua RT  : ${FinanceReportHelper.formatRupiah(totalPengeluaranMenunggu)}")
        }
        appendLine()
        appendLine("Rincian Pemasukan:")
        if (incomeByCategory.isEmpty()) {
            appendLine("- Belum ada pemasukan pada periode ini")
        } else {
            incomeByCategory.forEach { item ->
                appendLine("- ${item.category}: ${FinanceReportHelper.formatRupiah(item.total)} (${item.count}x)")
            }
        }
        appendLine()
        appendLine("Rincian Pengeluaran (Disetujui Ketua RT):")
        if (expenseByCategory.isEmpty()) {
            appendLine("- Belum ada pengeluaran disetujui pada periode ini")
        } else {
            expenseByCategory.forEach { item ->
                appendLine("- ${item.category}: ${FinanceReportHelper.formatRupiah(item.total)} (${item.count}x)")
            }
        }
        appendLine()
        appendLine("Rekap Iuran Warga:")
        appendLine("- Lunas: $duesLunasCount KK • Sebagian: $duesSebagianCount KK • Belum Lunas: $duesBelumLunasCount KK")
        appendLine("- Terkumpul: ${FinanceReportHelper.formatRupiah(duesCollectedNominal)} / ${FinanceReportHelper.formatRupiah(duesTargetNominal)} ($collectionPercentage%)")
        appendLine("- Total Tunggakan: ${FinanceReportHelper.formatRupiah(duesArrearsNominal)}")
        appendLine()
        append("Disusun oleh ${config.namaBendahara} & diketahui ${config.namaKetuaRt}")
    }
}

object FinanceReportHelper {
    private val MONTH_NAMES_ID = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val SHORT_MONTHS_ID = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    fun formatRupiah(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale("id", "ID"))
        return if (amount < 0L) {
            "-Rp ${formatter.format(-amount)}"
        } else {
            "Rp ${formatter.format(amount)}"
        }
    }

    fun currentBulanTahun(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun currentYear(calendar: Calendar = Calendar.getInstance()): String =
        calendar.get(Calendar.YEAR).toString()

    fun currentTanggalDdMmYyyy(millis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date(millis))

    fun extractBulanTahunFromDate(tanggal: String): String {
        val clean = tanggal.trim()
        val dmy = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(clean)
        if (dmy != null) {
            val month = dmy.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: return currentBulanTahun()
            val year = dmy.groupValues[3]
            return String.format(Locale.US, "%s-%02d", year, month)
        }
        val ymd = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").matchEntire(clean)
        if (ymd != null) {
            val year = ymd.groupValues[1]
            val month = ymd.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: return currentBulanTahun()
            return String.format(Locale.US, "%s-%02d", year, month)
        }
        return ""
    }

    fun extractDayOfMonth(tanggal: String): Int? {
        val clean = tanggal.trim()
        val dmy = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(clean)
        if (dmy != null) return dmy.groupValues[1].toIntOrNull()
        val ymd = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").matchEntire(clean)
        if (ymd != null) return ymd.groupValues[3].toIntOrNull()
        return null
    }

    fun formatBulanLabel(bulanTahun: String): String {
        val parts = bulanTahun.trim().split("-")
        if (parts.size != 2) return bulanTahun
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: return bulanTahun) - 1
        return if (monthIdx in 0..11) "${MONTH_NAMES_ID[monthIdx]} $year" else bulanTahun
    }

    fun formatShortBulanLabel(bulanTahun: String): String {
        val parts = bulanTahun.trim().split("-")
        if (parts.size != 2) return bulanTahun
        val yearShort = parts[0].takeLast(2)
        val monthIdx = (parts[1].toIntOrNull() ?: return bulanTahun) - 1
        return if (monthIdx in 0..11) "${SHORT_MONTHS_ID[monthIdx]} '$yearShort" else bulanTahun
    }

    fun generateDeterministicDuesId(bulanTahun: String, jenisIuran: DuesType, kkKey: String): String {
        val sanitizedKk = kkKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "kk" }
        return "dues_${bulanTahun}_${jenisIuran.code}_$sanitizedKk".take(120)
    }

    fun buildPeriodReport(
        allTransactions: List<CashTransaction>,
        allDues: List<DuesRecord>,
        periodType: ReportPeriodType,
        selectedDate: String,
        selectedBulanTahun: String,
        selectedYear: String
    ): FinancePeriodReport {
        val effectiveAllIncome = allTransactions
            .filter { it.tipeEnum() == CashFlowType.PEMASUKAN }
            .sumOf { it.nominal }
        val effectiveAllExpense = allTransactions
            .filter { it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI }
            .sumOf { it.nominal }
        val saldoAllTime = effectiveAllIncome - effectiveAllExpense

        val periodTx = filterTransactionsByPeriod(
            transactions = allTransactions,
            periodType = periodType,
            selectedDate = selectedDate,
            selectedBulanTahun = selectedBulanTahun,
            selectedYear = selectedYear
        )

        val periodDues = when (periodType) {
            ReportPeriodType.HARIAN -> allDues.filter {
                it.bulanTahun == extractBulanTahunFromDate(selectedDate).ifBlank { selectedBulanTahun }
            }
            ReportPeriodType.BULANAN -> allDues.filter { it.bulanTahun == selectedBulanTahun }
            ReportPeriodType.TAHUNAN -> allDues.filter { it.bulanTahun.startsWith("$selectedYear-") }
            ReportPeriodType.SEMUA -> allDues
        }

        val saldoAwal = when (periodType) {
            ReportPeriodType.BULANAN -> {
                allTransactions.filter { it.bulanTahun < selectedBulanTahun }.sumOf { signedNet(it) }
            }
            ReportPeriodType.TAHUNAN -> {
                allTransactions.filter { it.bulanTahun.take(4) < selectedYear }.sumOf { signedNet(it) }
            }
            ReportPeriodType.HARIAN -> {
                val targetTime = parseDateSortable(selectedDate)
                if (targetTime != null) {
                    allTransactions.filter { (parseDateSortable(it.tanggalTransaksi) ?: Long.MAX_VALUE) < targetTime }
                        .sumOf { signedNet(it) }
                } else 0L
            }
            ReportPeriodType.SEMUA -> 0L
        }

        val incomeTx = periodTx.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }
        val approvedExpenseTx = periodTx.filter {
            it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
        }
        val pendingExpenseTx = periodTx.filter {
            it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.MENUNGGU
        }

        val totalIn = incomeTx.sumOf { it.nominal }
        val totalOutApproved = approvedExpenseTx.sumOf { it.nominal }
        val totalOutPending = pendingExpenseTx.sumOf { it.nominal }
        val surplus = totalIn - totalOutApproved
        val saldoAkhir = if (periodType == ReportPeriodType.SEMUA) saldoAllTime else saldoAwal + surplus

        val incomeCategories = incomeTx.groupBy { it.kategoriEnum().label }
            .map { (cat, list) -> CategoryBreakdownItem(cat, list.sumOf { it.nominal }, list.size) }
            .sortedByDescending { it.total }
        val expenseCategories = approvedExpenseTx.groupBy { it.kategoriEnum().label }
            .map { (cat, list) -> CategoryBreakdownItem(cat, list.sumOf { it.nominal }, list.size) }
            .sortedByDescending { it.total }

        val chartPoints = buildChartSeries(
            transactions = allTransactions,
            periodTx = periodTx,
            periodType = periodType,
            selectedYear = selectedYear,
            selectedBulanTahun = selectedBulanTahun
        )

        val lunasCount = periodDues.count { it.statusBayarEnum() == DuesPaymentStatus.LUNAS }
        val sebagianCount = periodDues.count { it.statusBayarEnum() == DuesPaymentStatus.SEBAGIAN }
        val belumCount = periodDues.count { it.statusBayarEnum() == DuesPaymentStatus.BELUM_LUNAS }
        val pendingVerifyCount = periodDues.count { it.verifikasiEnum() == TreasurerVerifyStatus.MENUNGGU }
        val targetDues = periodDues.sumOf { it.nominal }
        val collectedDues = periodDues.sumOf { it.nominalDibayar.coerceAtMost(it.nominal) }
        val arrearsDues = periodDues.sumOf { it.sisaTagihan() }

        // Arrears summary across ALL unpaid/partial dues so treasurer sees total KK arrears clearly
        val arrearsByKk = allDues
            .filter { it.sisaTagihan() > 0L }
            .groupBy { it.householdId.ifBlank { it.nomorKk } }
            .map { (key, list) ->
                val head = list.first()
                KkArrearsSummary(
                    householdId = head.householdId.ifBlank { key },
                    nomorKk = head.nomorKk,
                    kepalaKeluarga = head.kepalaKeluarga,
                    nomorRumah = head.nomorRumah,
                    unpaidBillsCount = list.size,
                    totalArrearsNominal = list.sumOf { it.sisaTagihan() },
                    monthsList = list.map { "${formatShortBulanLabel(it.bulanTahun)} (${it.jenisIuranEnum().shortLabel})" }.distinct()
                )
            }
            .sortedByDescending { it.totalArrearsNominal }

        val label = when (periodType) {
            ReportPeriodType.HARIAN -> "Tanggal $selectedDate"
            ReportPeriodType.BULANAN -> formatBulanLabel(selectedBulanTahun)
            ReportPeriodType.TAHUNAN -> "Tahun $selectedYear"
            ReportPeriodType.SEMUA -> "Seluruh Periode"
        }

        return FinancePeriodReport(
            periodLabel = label,
            saldoKasKeseluruhan = saldoAllTime,
            saldoAwalPeriode = saldoAwal,
            totalPemasukan = totalIn,
            totalPengeluaranDisetujui = totalOutApproved,
            totalPengeluaranMenunggu = totalOutPending,
            surplusDefisit = surplus,
            saldoAkhirPeriode = saldoAkhir,
            incomeByCategory = incomeCategories,
            expenseByCategory = expenseCategories,
            chartPoints = chartPoints,
            duesTotalBills = periodDues.size,
            duesLunasCount = lunasCount,
            duesSebagianCount = sebagianCount,
            duesBelumLunasCount = belumCount,
            duesPendingVerifyCount = pendingVerifyCount,
            duesTargetNominal = targetDues,
            duesCollectedNominal = collectedDues,
            duesArrearsNominal = arrearsDues,
            arrearsByKk = arrearsByKk
        )
    }

    fun filterTransactionsByPeriod(
        transactions: List<CashTransaction>,
        periodType: ReportPeriodType,
        selectedDate: String,
        selectedBulanTahun: String,
        selectedYear: String
    ): List<CashTransaction> = when (periodType) {
        ReportPeriodType.HARIAN -> transactions.filter {
            normalizeDdMmYyyy(it.tanggalTransaksi) == normalizeDdMmYyyy(selectedDate)
        }
        ReportPeriodType.BULANAN -> transactions.filter { it.bulanTahun == selectedBulanTahun }
        ReportPeriodType.TAHUNAN -> transactions.filter { it.bulanTahun.startsWith("$selectedYear-") }
        ReportPeriodType.SEMUA -> transactions
    }

    private fun buildChartSeries(
        transactions: List<CashTransaction>,
        periodTx: List<CashTransaction>,
        periodType: ReportPeriodType,
        selectedYear: String,
        selectedBulanTahun: String
    ): List<CashFlowChartPoint> = when (periodType) {
        ReportPeriodType.TAHUNAN -> {
            (1..12).map { m ->
                val ym = String.format(Locale.US, "%s-%02d", selectedYear, m)
                val monthTx = transactions.filter { it.bulanTahun == ym }
                CashFlowChartPoint(
                    label = SHORT_MONTHS_ID[m - 1],
                    pemasukan = monthTx.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }.sumOf { it.nominal },
                    pengeluaran = monthTx.filter {
                        it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                    }.sumOf { it.nominal }
                )
            }.filter { point ->
                point.pemasukan > 0L || point.pengeluaran > 0L
            }.ifEmpty {
                listOf(CashFlowChartPoint(SHORT_MONTHS_ID[Calendar.getInstance().get(Calendar.MONTH)], 0L, 0L))
            }
        }
        ReportPeriodType.BULANAN -> {
            val weeks = listOf(
                "Mg 1 (1-7)" to (1..7),
                "Mg 2 (8-14)" to (8..14),
                "Mg 3 (15-21)" to (15..21),
                "Mg 4 (22-31)" to (22..31)
            )
            weeks.map { (label, range) ->
                val bucketTx = periodTx.filter { (extractDayOfMonth(it.tanggalTransaksi) ?: 1) in range }
                CashFlowChartPoint(
                    label = label.substringBefore(" "),
                    pemasukan = bucketTx.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }.sumOf { it.nominal },
                    pengeluaran = bucketTx.filter {
                        it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                    }.sumOf { it.nominal }
                )
            }
        }
        ReportPeriodType.HARIAN -> {
            listOf(
                CashFlowChartPoint(
                    label = "Hari Ini",
                    pemasukan = periodTx.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }.sumOf { it.nominal },
                    pengeluaran = periodTx.filter {
                        it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                    }.sumOf { it.nominal }
                )
            )
        }
        ReportPeriodType.SEMUA -> {
            val months = transactions.map { it.bulanTahun }
                .filter { Regex("^\\d{4}-\\d{2}$").matches(it) }
                .distinct()
                .sorted()
                .takeLast(6)
            if (months.isEmpty()) {
                listOf(CashFlowChartPoint(formatShortBulanLabel(selectedBulanTahun), 0L, 0L))
            } else {
                months.map { ym ->
                    val monthTx = transactions.filter { it.bulanTahun == ym }
                    CashFlowChartPoint(
                        label = formatShortBulanLabel(ym),
                        pemasukan = monthTx.filter { it.tipeEnum() == CashFlowType.PEMASUKAN }.sumOf { it.nominal },
                        pengeluaran = monthTx.filter {
                            it.tipeEnum() == CashFlowType.PENGELUARAN && it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                        }.sumOf { it.nominal }
                    )
                }
            }
        }
    }

    private fun signedNet(tx: CashTransaction): Long = when {
        tx.tipeEnum() == CashFlowType.PEMASUKAN -> tx.nominal
        tx.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI -> -tx.nominal
        else -> 0L
    }

    private fun normalizeDdMmYyyy(raw: String): String {
        val clean = raw.trim()
        val dmy = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(clean)
        if (dmy != null) {
            val d = dmy.groupValues[1].toIntOrNull() ?: return clean
            val m = dmy.groupValues[2].toIntOrNull() ?: return clean
            val y = dmy.groupValues[3].toIntOrNull() ?: return clean
            return String.format(Locale.US, "%02d-%02d-%04d", d, m, y)
        }
        return clean
    }

    private fun parseDateSortable(raw: String): Long? {
        val clean = raw.trim()
        val dmy = Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(clean) ?: return null
        val d = dmy.groupValues[1].toLongOrNull() ?: return null
        val m = dmy.groupValues[2].toLongOrNull() ?: return null
        val y = dmy.groupValues[3].toLongOrNull() ?: return null
        return y * 10000L + m * 100L + d
    }
}
