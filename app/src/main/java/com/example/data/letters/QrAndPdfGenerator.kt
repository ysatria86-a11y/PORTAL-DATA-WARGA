package com.example.data.letters

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.CoverLetter
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterTemplateConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.FileOutputStream
import java.io.OutputStream

object QrAndPdfGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.ifBlank { "RT02-RW08-PASIR-KUDA" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun buildCoverLetterPdfDocument(
        letter: CoverLetter,
        config: LetterTemplateConfig = LetterTemplateConfig()
    ): PdfDocument {
        val pageWidth = 595
        val pageHeight = 842
        val marginLeft = 48f
        val marginRight = 48f
        val contentWidth = pageWidth - marginLeft - marginRight

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        canvas.drawColor(Color.WHITE)

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val smallMonoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 2.0f
        }
        val thinLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        }

        val centerX = pageWidth / 2f
        var y = 46f

        // Kop Pengurus RT Setempat (mengikuti ketentuan administrasi wilayah lokal, bukan instansi atas)
        canvas.drawText(config.kopLine1(), centerX, y, headerTitlePaint)
        y += 15f
        canvas.drawText(config.kopLine2(), centerX, y, headerTitlePaint)
        if (config.kopLine3().isNotBlank()) {
            y += 14f
            canvas.drawText(config.kopLine3(), centerX, y, headerSubPaint)
        }
        y += 11f
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, linePaint)
        y += 3f
        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, thinLinePaint)
        y += 24f

        // Judul & Nomor Surat
        val docTitle = letter.letterTypeEnum().label.uppercase()
        canvas.drawText(docTitle, centerX, y, titlePaint)
        val titleWidth = titlePaint.measureText(docTitle)
        canvas.drawLine(centerX - titleWidth / 2f, y + 3f, centerX + titleWidth / 2f, y + 3f, thinLinePaint)
        y += 16f
        canvas.drawText("Nomor: ${letter.nomorSurat}", centerX, y, headerSubPaint)
        y += 22f

        // Paragraf Pembuka dari template surat yang dapat diedit
        y = drawWrappedText(
            canvas = canvas,
            text = letter.effectiveBody(config),
            x = marginLeft,
            startY = y,
            maxWidth = contentWidth,
            lineHeight = 14.5f,
            paint = bodyPaint
        )
        y += 8f

        // Tabel Biodata Warga
        val labelWidth = 145f
        val rows = listOf(
            "Nama Lengkap" to letter.namaWarga,
            "NIK" to letter.nik,
            "No. Kartu Keluarga" to letter.nomorKk.ifBlank { "-" },
            "Tempat / Tgl Lahir" to letter.tempatTanggalLahir.ifBlank { "-" },
            "Jenis Kelamin" to letter.jenisKelamin,
            "Agama" to letter.agama.ifBlank { "-" },
            "Status Perkawinan" to letter.statusPerkawinan.ifBlank { "-" },
            "Pekerjaan" to letter.pekerjaan.ifBlank { "-" },
            "Alamat Domisili" to letter.alamat,
            "Keperluan" to letter.keperluan
        )

        rows.forEach { (label, value) ->
            canvas.drawText(label, marginLeft + 8f, y, bodyPaint)
            canvas.drawText(":", marginLeft + labelWidth, y, bodyPaint)
            val usedPaint = if (label == "Nama Lengkap" || label == "NIK") boldBodyPaint else bodyPaint
            y = drawWrappedText(
                canvas = canvas,
                text = value,
                x = marginLeft + labelWidth + 12f,
                startY = y,
                maxWidth = contentWidth - labelWidth - 12f,
                lineHeight = 14f,
                paint = usedPaint
            )
            y += 3f
        }

        y += 8f
        y = drawWrappedText(
            canvas = canvas,
            text = "Demikian surat pengantar/keterangan tingkat RT ini diterbitkan sesuai kewenangan pengurus lingkungan setempat untuk dipergunakan sebagaimana mestinya.",
            x = marginLeft,
            startY = y,
            maxWidth = contentWidth,
            lineHeight = 14.5f,
            paint = bodyPaint
        )
        y += 18f

        // Blok Tanda Tangan Sesuai Kewenangan & QR Code Verifikasi
        val signX = pageWidth - marginRight - 210f
        val signCenterX = signX + 105f
        val centeredSignPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }
        val centeredBoldSignPaint = Paint(boldBodyPaint).apply { textAlign = Paint.Align.CENTER }
        val centeredSmallPaint = Paint(smallMonoPaint).apply { textAlign = Paint.Align.CENTER }

        val cityName = config.kota.replace("Kota ", "", ignoreCase = true)
            .replace("Kabupaten ", "", ignoreCase = true)
            .ifBlank { "Bogor" }
        canvas.drawText("$cityName, ${letter.tanggalSurat}", signCenterX, y, centeredSignPaint)
        y += 14f
        canvas.drawText(letter.penandatanganJabatan, signCenterX, y, centeredSignPaint)
        y += 12f
        canvas.drawText("Kewenangan: ${letter.signerAuthorityEnum().label}", signCenterX, y, centeredSmallPaint)
        y += 8f

        val isApprovedAndSigned = letter.approvalStatusEnum() == LetterApprovalStatus.DISETUJUI &&
            letter.signedDigital &&
            letter.qrPayload.isNotBlank()

        if (isApprovedAndSigned) {
            val qrSize = 86
            val qrBitmap = generateQrBitmap(letter.qrPayload, 256)
            val left = (signCenterX - qrSize / 2f).toInt()
            val top = y.toInt()
            canvas.drawBitmap(
                qrBitmap,
                null,
                Rect(left, top, left + qrSize, top + qrSize),
                null
            )
            y += qrSize + 11f
            canvas.drawText("DISAHKAN SECARA DIGITAL • QR VALID", signCenterX, y, centeredSmallPaint)
            y += 10f
            canvas.drawText(letter.signatureCode, signCenterX, y, centeredSmallPaint)
            y += 13f
        } else {
            y += 42f
            val statusNotice = when (letter.approvalStatusEnum()) {
                LetterApprovalStatus.DITOLAK -> "(Pengajuan Ditolak Ketua RT)"
                LetterApprovalStatus.MENUNGGU -> "(Menunggu Persetujuan Ketua RT)"
                LetterApprovalStatus.DISETUJUI -> "(Draf / Belum Disahkan QR)"
            }
            canvas.drawText(statusNotice, signCenterX, y, centeredSmallPaint)
            y += 14f
        }

        canvas.drawText(letter.penandatanganNama, signCenterX, y, centeredBoldSignPaint)
        val nameWidth = centeredBoldSignPaint.measureText(letter.penandatanganNama).coerceAtLeast(120f)
        canvas.drawLine(signCenterX - nameWidth / 2f, y + 3f, signCenterX + nameWidth / 2f, y + 3f, thinLinePaint)

        // Footer disclaimer kepatuhan kewenangan administratif
        val footerTopY = pageHeight - 54f
        canvas.drawLine(marginLeft, footerTopY, pageWidth - marginRight, footerTopY, thinLinePaint)
        drawWrappedText(
            canvas = canvas,
            text = config.catatanKewenangan.ifBlank { LetterTemplateConfig.DEFAULT_AUTHORITY_DISCLAIMER },
            x = marginLeft,
            startY = footerTopY + 11f,
            maxWidth = contentWidth,
            lineHeight = 10.5f,
            paint = disclaimerPaint
        )

        pdf.finishPage(page)
        return pdf
    }

    fun writeCoverLetterPdf(
        outputStream: OutputStream,
        letter: CoverLetter,
        config: LetterTemplateConfig = LetterTemplateConfig()
    ) {
        val pdf = buildCoverLetterPdfDocument(letter, config)
        try {
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    fun printCoverLetter(
        context: Context,
        letter: CoverLetter,
        config: LetterTemplateConfig = LetterTemplateConfig()
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(PrintManager::class.java)
            ?: error("Layanan cetak Android tidak tersedia di perangkat ini.")
        val jobName = "Surat_${letter.letterTypeEnum().shortLabel}_${letter.namaWarga.replace(" ", "_")}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writeCoverLetterPdf(out, letter, config)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Gagal menyiapkan dokumen cetak.")
                }
            }
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
        )
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ): Float {
        val words = text.trim().split(Regex("\\s+"))
        if (words.isEmpty() || (words.size == 1 && words[0].isEmpty())) {
            return startY + lineHeight
        }
        var currentLine = StringBuilder()
        var y = startY
        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = StringBuilder(candidate)
            } else {
                canvas.drawText(currentLine.toString(), x, y, paint)
                y += lineHeight
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            canvas.drawText(currentLine.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }
}
