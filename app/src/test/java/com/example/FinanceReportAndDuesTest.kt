package com.example

import com.example.data.finance.FinanceMediaAndExportHelper
import com.example.data.model.CashCategory
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinanceReportHelper
import com.example.data.model.ReportPeriodType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class FinanceReportAndDuesTest {

    private val sampleConfig = DuesConfig(
        tarifBulanan = 50_000L,
        tarifKeamanan = 25_000L,
        tarifKebersihan = 20_000L,
        tarifSosial = 10_000L,
        tarifKegiatan = 30_000L,
        jatuhTempoHari = 10,
        namaBankRekening = "BCA 1234567890",
        namaBendahara = "Ibu Rina",
        namaKetuaRt = "Bpk. Fauzi"
    )

    @Test
    fun buildPeriodReport_onlyApprovedExpensesReduceSaldoKas() {
        val transactions = listOf(
            CashTransaction(
                id = "tx1",
                tipe = CashFlowType.PEMASUKAN.label,
                kategori = CashCategory.IURAN_BULANAN_WARGA.label,
                judul = "Iuran Oktober",
                nominal = 500_000L,
                tanggalTransaksi = "05-10-2026",
                bulanTahun = "2026-10",
                statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label
            ),
            CashTransaction(
                id = "tx2",
                tipe = CashFlowType.PEMASUKAN.label,
                kategori = CashCategory.SUMBANGAN_WARGA.label,
                judul = "Sumbangan November",
                nominal = 300_000L,
                tanggalTransaksi = "02-11-2026",
                bulanTahun = "2026-11",
                statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label
            ),
            CashTransaction(
                id = "tx3",
                tipe = CashFlowType.PENGELUARAN.label,
                kategori = CashCategory.KEBERSIHAN.label,
                judul = "Angkut Sampah",
                nominal = 120_000L,
                tanggalTransaksi = "10-11-2026",
                bulanTahun = "2026-11",
                statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label
            ),
            CashTransaction(
                id = "tx4",
                tipe = CashFlowType.PENGELUARAN.label,
                kategori = CashCategory.PERAWATAN_FASILITAS.label,
                judul = "Perbaikan Pos Ronda",
                nominal = 200_000L,
                tanggalTransaksi = "11-11-2026",
                bulanTahun = "2026-11",
                statusPersetujuan = ExpenseApprovalStatus.MENUNGGU.label
            ),
            CashTransaction(
                id = "tx5",
                tipe = CashFlowType.PENGELUARAN.label,
                kategori = CashCategory.OPERASIONAL_RT.label,
                judul = "Pembelian Ditolak",
                nominal = 90_000L,
                tanggalTransaksi = "12-11-2026",
                bulanTahun = "2026-11",
                statusPersetujuan = ExpenseApprovalStatus.DITOLAK.label
            )
        )

        val reportNov = FinanceReportHelper.buildPeriodReport(
            allTransactions = transactions,
            allDues = emptyList(),
            periodType = ReportPeriodType.BULANAN,
            selectedDate = "11-11-2026",
            selectedBulanTahun = "2026-11",
            selectedYear = "2026"
        )

        assertEquals(500_000L, reportNov.saldoAwalPeriode)
        assertEquals(300_000L, reportNov.totalPemasukan)
        assertEquals(120_000L, reportNov.totalPengeluaranDisetujui)
        assertEquals(200_000L, reportNov.totalPengeluaranMenunggu)
        assertEquals(180_000L, reportNov.surplusDefisit)
        assertEquals(680_000L, reportNov.saldoAkhirPeriode)
        assertEquals(680_000L, reportNov.saldoKasKeseluruhan)
    }

    @Test
    fun duesStatusResolution_andArrearsAggregation_workAccurately() {
        assertEquals(DuesPaymentStatus.BELUM_LUNAS, DuesRecord.resolveStatus(50_000L, 0L, DuesPaymentStatus.BELUM_LUNAS))
        assertEquals(DuesPaymentStatus.SEBAGIAN, DuesRecord.resolveStatus(50_000L, 20_000L, DuesPaymentStatus.BELUM_LUNAS))
        assertEquals(DuesPaymentStatus.LUNAS, DuesRecord.resolveStatus(50_000L, 50_000L, DuesPaymentStatus.BELUM_LUNAS))

        val dues = listOf(
            DuesRecord(
                id = "d1",
                householdId = "kk1",
                nomorKk = "32710001",
                kepalaKeluarga = "Hendra",
                nomorRumah = "04",
                bulanTahun = "2026-11",
                jenisIuran = DuesType.BULANAN.label,
                nominal = 50_000L,
                nominalDibayar = 50_000L,
                statusBayar = DuesPaymentStatus.LUNAS.label
            ),
            DuesRecord(
                id = "d2",
                householdId = "kk2",
                nomorKk = "32710002",
                kepalaKeluarga = "Ahmad",
                nomorRumah = "12",
                bulanTahun = "2026-10",
                jenisIuran = DuesType.KEAMANAN.label,
                nominal = 25_000L,
                nominalDibayar = 10_000L,
                statusBayar = DuesPaymentStatus.SEBAGIAN.label
            ),
            DuesRecord(
                id = "d3",
                householdId = "kk2",
                nomorKk = "32710002",
                kepalaKeluarga = "Ahmad",
                nomorRumah = "12",
                bulanTahun = "2026-11",
                jenisIuran = DuesType.BULANAN.label,
                nominal = 50_000L,
                nominalDibayar = 0L,
                statusBayar = DuesPaymentStatus.BELUM_LUNAS.label
            )
        )

        val report = FinanceReportHelper.buildPeriodReport(
            allTransactions = emptyList(),
            allDues = dues,
            periodType = ReportPeriodType.SEMUA,
            selectedDate = "11-11-2026",
            selectedBulanTahun = "2026-11",
            selectedYear = "2026"
        )

        assertEquals(1, report.arrearsByKk.size)
        val ahmadArrears = report.arrearsByKk.first()
        assertEquals("Ahmad", ahmadArrears.kepalaKeluarga)
        assertEquals(2, ahmadArrears.unpaidBillsCount)
        assertEquals(65_000L, ahmadArrears.totalArrearsNominal)
        assertEquals(1, report.duesLunasCount)
        assertEquals(1, report.duesSebagianCount)
        assertEquals(1, report.duesBelumLunasCount)
    }

    @Test
    fun deterministicDuesId_isStableAndUnique() {
        val id1 = FinanceReportHelper.generateDeterministicDuesId("2026-11", DuesType.BULANAN, "kk_01")
        val id2 = FinanceReportHelper.generateDeterministicDuesId("2026-11", DuesType.BULANAN, "kk_01")
        val id3 = FinanceReportHelper.generateDeterministicDuesId("2026-11", DuesType.KEAMANAN, "kk_01")
        assertEquals(id1, id2)
        assertNotEquals(id1, id3)
    }

    @Test
    fun whatsappReminderAndExcelXmlExport_produceValidOutput() {
        val dues = DuesRecord(
            id = "d_wa",
            householdId = "kk_wa",
            nomorKk = "32710009",
            kepalaKeluarga = "Budi & Santi",
            nomorRumah = "07",
            bulanTahun = "2026-11",
            jenisIuran = DuesType.KEBERSIHAN.label,
            nominal = 20_000L,
            nominalDibayar = 5_000L,
            statusBayar = DuesPaymentStatus.SEBAGIAN.label
        )
        val waText = dues.toWhatsAppReminderText(sampleConfig)
        assertTrue(waText.contains("Budi & Santi"))
        assertTrue(waText.contains("Rp 15.000"))
        assertTrue(waText.contains("BCA 1234567890"))

        val tx = listOf(
            CashTransaction(
                id = "tx_xml",
                tipe = CashFlowType.PEMASUKAN.label,
                kategori = CashCategory.DANA_KEGIATAN.label,
                judul = "Dana Kerja Bakti & Fogging",
                nominal = 250_000L,
                tanggalTransaksi = "15-11-2026",
                bulanTahun = "2026-11",
                statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label
            )
        )
        val report = FinanceReportHelper.buildPeriodReport(
            allTransactions = tx,
            allDues = listOf(dues),
            periodType = ReportPeriodType.BULANAN,
            selectedDate = "15-11-2026",
            selectedBulanTahun = "2026-11",
            selectedYear = "2026"
        )
        val baos = ByteArrayOutputStream()
        FinanceMediaAndExportHelper.writeFinancialExcelXml(baos, report, tx, listOf(dues))
        val xml = baos.toString(Charsets.UTF_8.name())
        assertTrue(xml.contains("""<Worksheet ss:Name="Ringkasan Keuangan">"""))
        assertTrue(xml.contains("""<Worksheet ss:Name="Buku Kas">"""))
        assertTrue(xml.contains("""<Worksheet ss:Name="Iuran Warga KK">"""))
        assertTrue(xml.contains("Dana Kerja Bakti &amp; Fogging"))
        assertTrue(xml.contains("Budi &amp; Santi"))
    }
}
