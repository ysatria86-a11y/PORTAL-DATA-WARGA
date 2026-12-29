package com.example.data.finance

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.letters.QrAndPdfGenerator
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.DuesConfig
import com.example.data.model.DuesRecord
import com.example.data.model.FinancePeriodReport
import com.example.data.model.FinanceReportHelper
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class EncodedPhotoProof(
    val fileName: String,
    val base64: String
)

object FinanceMediaAndExportHelper {

    fun encodeUriToCompressedBase64(context: Context, uri: Uri): Result<EncodedPhotoProof> {
        return runCatching {
            val fileName = resolveDisplayName(context, uri).ifBlank { "bukti_transaksi.jpg" }.take(120)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Tidak dapat membaca file gambar yang dipilih.")

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            val srcW = boundsOpts.outWidth.coerceAtLeast(1)
            val srcH = boundsOpts.outHeight.coerceAtLeast(1)

            var sampleSize = 1
            while (srcW / sampleSize > 1280 || srcH / sampleSize > 1280) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: error("Format gambar tidak dapat diproses.")

            val maxDim = max(decoded.width, decoded.height)
            val scaled = if (maxDim > 720) {
                val ratio = 720f / maxDim.toFloat()
                val newW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val newH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, newW, newH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            var quality = 74
            var compressedBytes: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                compressedBytes = baos.toByteArray()
                quality -= 10
            } while (compressedBytes.size > 110_000 && quality >= 25)

            scaled.recycle()

            val b64 = Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
            require(b64.length <= 195_000) { "Ukuran foto bukti terlalu besar setelah kompresi." }
            EncodedPhotoProof(fileName = fileName, base64 = b64)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx).orEmpty()
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    }

    fun writeFinancialReportPdf(
        outputStream: OutputStream,
        report: FinancePeriodReport,
        transactions: List<CashTransaction>,
        dues: List<DuesRecord>,
        config: DuesConfig
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 45, 92)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boxFillPaint = Paint().apply {
            color = Color.rgb(241, 245, 251)
            style = Paint.Style.FILL
        }
        val linePaint = Paint().apply {
            color = Color.rgb(160, 175, 195)
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 44f

        fun drawHeader(c: Canvas) {
            c.drawText("PENGURUS RUKUN TETANGGA 02 / RW 08", pageWidth / 2f, y, headerPaint)
            y += 14f
            c.drawText("KELURAHAN PASIR KUDA • KECAMATAN BOGOR BARAT • KOTA BOGOR", pageWidth / 2f, y, subHeaderPaint)
            y += 16f
            c.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = Color.BLACK; strokeWidth = 1.6f })
            y += 18f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
                canvas.drawText(
                    "Laporan Keuangan RT 02 RW 08 — ${report.periodLabel} (Halaman $pageNum)",
                    margin,
                    y,
                    bodyBoldPaint
                )
                y += 18f
            }
        }

        drawHeader(canvas)

        canvas.drawText("LAPORAN TRANSPARANSI KEUANGAN & IURAN WARGA", pageWidth / 2f, y, headerPaint)
        y += 15f
        canvas.drawText("Periode: ${report.periodLabel}", pageWidth / 2f, y, subHeaderPaint)
        y += 20f

        // Summary box
        canvas.drawRect(margin, y, pageWidth - margin, y + 84f, boxFillPaint)
        canvas.drawRect(margin, y, pageWidth - margin, y + 84f, Paint().apply {
            color = Color.rgb(180, 196, 220)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })
        var boxY = y + 17f
        canvas.drawText("Saldo Awal Periode: ${FinanceReportHelper.formatRupiah(report.saldoAwalPeriode)}", margin + 12f, boxY, bodyPaint)
        canvas.drawText("Saldo Akhir Kas RT: ${FinanceReportHelper.formatRupiah(report.saldoAkhirPeriode)}", pageWidth / 2f + 8f, boxY, bodyBoldPaint)
        boxY += 18f
        canvas.drawText("Total Pemasukan: ${FinanceReportHelper.formatRupiah(report.totalPemasukan)}", margin + 12f, boxY, bodyPaint)
        canvas.drawText("Pengeluaran Sah: ${FinanceReportHelper.formatRupiah(report.totalPengeluaranDisetujui)}", pageWidth / 2f + 8f, boxY, bodyPaint)
        boxY += 18f
        canvas.drawText("Surplus / Defisit: ${FinanceReportHelper.formatRupiah(report.surplusDefisit)}", margin + 12f, boxY, bodyPaint)
        canvas.drawText("Menunggu ACC Ketua RT: ${FinanceReportHelper.formatRupiah(report.totalPengeluaranMenunggu)}", pageWidth / 2f + 8f, boxY, bodyPaint)
        boxY += 18f
        canvas.drawText(
            "Kolektibilitas Iuran: ${report.duesLunasCount} Lunas / ${report.duesTotalBills} Tagihan (${report.collectionPercentage}%) • Tunggakan: ${FinanceReportHelper.formatRupiah(report.duesArrearsNominal)}",
            margin + 12f,
            boxY,
            bodyBoldPaint
        )
        y += 102f

        // Category breakdown
        canvas.drawText("1. Ringkasan per Kategori", margin, y, sectionTitlePaint)
        y += 16f
        report.incomeByCategory.forEach { item ->
            ensureSpace(16f)
            canvas.drawText("[+] ${item.category} (${item.count}x)", margin + 8f, y, bodyPaint)
            canvas.drawText(FinanceReportHelper.formatRupiah(item.total), pageWidth - margin - 110f, y, bodyBoldPaint)
            y += 15f
        }
        report.expenseByCategory.forEach { item ->
            ensureSpace(16f)
            canvas.drawText("[-] ${item.category} (${item.count}x)", margin + 8f, y, bodyPaint)
            canvas.drawText(FinanceReportHelper.formatRupiah(item.total), pageWidth - margin - 110f, y, bodyBoldPaint)
            y += 15f
        }
        y += 12f

        // Transaction ledger
        ensureSpace(40f)
        canvas.drawText("2. Rincian Arus Kas (${transactions.size} Transaksi)", margin, y, sectionTitlePaint)
        y += 16f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 13f
        transactions.forEach { tx ->
            ensureSpace(26f)
            val sign = if (tx.tipeEnum() == CashFlowType.PEMASUKAN) "+" else "-"
            canvas.drawText("${tx.tanggalTransaksi} • ${tx.judul.take(42)}", margin, y, bodyBoldPaint)
            canvas.drawText("$sign ${FinanceReportHelper.formatRupiah(tx.nominal)}", pageWidth - margin - 115f, y, bodyBoldPaint)
            y += 12f
            canvas.drawText(
                "${tx.kategoriEnum().label} • ${tx.persetujuanEnum().shortLabel} • PIC: ${tx.picNama.ifBlank { "-" }}",
                margin + 8f,
                y,
                Paint(bodyPaint).apply { color = Color.DKGRAY; textSize = 8.5f }
            )
            y += 14f
        }

        if (dues.isNotEmpty()) {
            y += 10f
            ensureSpace(36f)
            canvas.drawText("3. Rekap Status Iuran Warga (${dues.size} KK/Tagihan)", margin, y, sectionTitlePaint)
            y += 16f
            dues.forEach { d ->
                ensureSpace(18f)
                canvas.drawText(
                    "Rumah ${d.nomorRumah} • ${d.kepalaKeluarga.take(24)} (${d.jenisIuranEnum().shortLabel})",
                    margin,
                    y,
                    bodyPaint
                )
                canvas.drawText(
                    "${d.statusBayarEnum().label} (${FinanceReportHelper.formatRupiah(d.nominalDibayar)}/${FinanceReportHelper.formatRupiah(d.nominal)})",
                    pageWidth - margin - 205f,
                    y,
                    bodyBoldPaint
                )
                y += 14f
            }
        }

        y += 24f
        ensureSpace(64f)
        canvas.drawText("Mengetahui, ${config.namaKetuaRt}", margin + 20f, y, bodyPaint)
        canvas.drawText("Disusun oleh, ${config.namaBendahara}", pageWidth - margin - 170f, y, bodyPaint)
        y += 38f
        canvas.drawText("______________________", margin + 20f, y, bodyPaint)
        canvas.drawText("______________________", pageWidth - margin - 170f, y, bodyPaint)

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    fun writeDuesReceiptPdf(
        outputStream: OutputStream,
        dues: DuesRecord,
        config: DuesConfig
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 460
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val borderPaint = Paint().apply {
            color = Color.rgb(20, 52, 102)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(24f, 24f, pageWidth - 24f, pageHeight - 24f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10.5f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var y = 54f
        canvas.drawText("KUITANSI PEMBAYARAN IURAN WARGA", pageWidth / 2f, y, titlePaint)
        y += 15f
        canvas.drawText("RT 02 / RW 08 KELURAHAN PASIR KUDA • KECAMATAN BOGOR BARAT", pageWidth / 2f, y, subPaint)
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, Paint().apply { color = Color.BLACK; strokeWidth = 1.4f })
        y += 24f

        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 48f, y, labelPaint)
            canvas.drawText(":  $value", 185f, y, valPaint)
            y += 20f
        }

        drawRow("Kepala Keluarga", "${dues.kepalaKeluarga} (No. Rumah ${dues.nomorRumah})")
        drawRow("Nomor KK", dues.nomorKk)
        drawRow("Jenis Iuran", dues.jenisIuranEnum().label)
        drawRow("Periode Tagihan", FinanceReportHelper.formatBulanLabel(dues.bulanTahun))
        drawRow("Total Tagihan", FinanceReportHelper.formatRupiah(dues.nominal))
        drawRow("Jumlah Dibayar", FinanceReportHelper.formatRupiah(dues.nominalDibayar))
        drawRow("Sisa Tagihan", FinanceReportHelper.formatRupiah(dues.sisaTagihan()))
        drawRow("Status Pembayaran", dues.statusBayarEnum().label.uppercase())
        drawRow("Tanggal & Metode", "${dues.tanggalBayar.ifBlank { "-" }} (${dues.metodeBayar.ifBlank { "-" }})")
        drawRow("Verifikasi Bendahara", "${dues.verifikasiEnum().label} ${if (dues.verifiedBy.isNotBlank()) "• ${dues.verifiedBy}" else ""}")

        val qrText = "KUITANSI_RT02|KK:${dues.nomorKk}|${dues.bulanTahun}|${dues.jenisIuranEnum().shortLabel}|BAYAR:${dues.nominalDibayar}|STATUS:${dues.statusBayar}"
        val qrBitmap = QrAndPdfGenerator.generateQrBitmap(qrText, 120)
        if (qrBitmap != null) {
            canvas.drawBitmap(qrBitmap, 48f, pageHeight - 138f, null)
        }
        canvas.drawText("Bendahara RT 02 RW 08", pageWidth - 190f, pageHeight - 108f, labelPaint)
        canvas.drawText(config.namaBendahara, pageWidth - 190f, pageHeight - 52f, valPaint)

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    /**
     * Generates a valid Microsoft Excel SpreadsheetML (.xls XML) workbook with 3 worksheets:
     * 1. Ringkasan Kas, 2. Buku Kas, 3. Rekap Iuran KK.
     */
    fun writeFinancialExcelXml(
        outputStream: OutputStream,
        report: FinancePeriodReport,
        transactions: List<CashTransaction>,
        dues: List<DuesRecord>
    ) {
        fun esc(raw: String): String = raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        fun row(vararg cells: Any): String = buildString {
            append("<Row>")
            cells.forEach { cell ->
                when (cell) {
                    is Number -> append("<Cell><Data ss:Type=\"Number\">$cell</Data></Cell>")
                    else -> append("<Cell><Data ss:Type=\"String\">${esc(cell.toString())}</Data></Cell>")
                }
            }
            appendLine("</Row>")
        }

        val xml = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<?mso-application progid="Excel.Sheet"?>""")
            appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")

            // Sheet 1: Ringkasan
            appendLine("""<Worksheet ss:Name="Ringkasan Keuangan"><Table>""")
            append(row("LAPORAN KEUANGAN RT 02 RW 08 KEL. PASIR KUDA", report.periodLabel))
            append(row("Metrik", "Nilai (Rp)"))
            append(row("Saldo Awal Periode", report.saldoAwalPeriode))
            append(row("Total Pemasukan", report.totalPemasukan))
            append(row("Pengeluaran Disetujui Ketua RT", report.totalPengeluaranDisetujui))
            append(row("Pengeluaran Menunggu Persetujuan", report.totalPengeluaranMenunggu))
            append(row("Surplus / Defisit Periode", report.surplusDefisit))
            append(row("Saldo Akhir Periode", report.saldoAkhirPeriode))
            append(row("Tagihan Iuran Terkumpul", report.duesCollectedNominal))
            append(row("Total Tunggakan Iuran", report.duesArrearsNominal))
            appendLine("</Table></Worksheet>")

            // Sheet 2: Buku Kas
            appendLine("""<Worksheet ss:Name="Buku Kas"><Table>""")
            append(row("Tanggal", "Bulan", "Tipe", "Kategori", "Judul", "Nominal (Rp)", "PIC", "Persetujuan Ketua RT", "Foto Bukti", "Keterangan"))
            transactions.forEach { tx ->
                append(
                    row(
                        tx.tanggalTransaksi,
                        tx.bulanTahun,
                        tx.tipeEnum().label,
                        tx.kategoriEnum().label,
                        tx.judul,
                        tx.nominal,
                        tx.picNama,
                        tx.persetujuanEnum().label,
                        if (tx.hasPhotoProof()) tx.buktiFotoNama.ifBlank { "Ada Foto" } else "-",
                        tx.deskripsi
                    )
                )
            }
            appendLine("</Table></Worksheet>")

            // Sheet 3: Rekap Iuran
            appendLine("""<Worksheet ss:Name="Iuran Warga KK"><Table>""")
            append(row("Bulan", "No. Rumah", "Kepala Keluarga", "No. KK", "Jenis Iuran", "Tagihan (Rp)", "Dibayar (Rp)", "Sisa (Rp)", "Status", "Metode", "Tanggal Bayar", "Verifikasi Bendahara"))
            dues.forEach { d ->
                append(
                    row(
                        d.bulanTahun,
                        d.nomorRumah,
                        d.kepalaKeluarga,
                        d.nomorKk,
                        d.jenisIuranEnum().label,
                        d.nominal,
                        d.nominalDibayar,
                        d.sisaTagihan(),
                        d.statusBayarEnum().label,
                        d.metodeBayar.ifBlank { "-" },
                        d.tanggalBayar.ifBlank { "-" },
                        d.verifikasiEnum().label
                    )
                )
            }
            appendLine("</Table></Worksheet>")

            appendLine("</Workbook>")
        }

        outputStream.write(xml.toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }
}
