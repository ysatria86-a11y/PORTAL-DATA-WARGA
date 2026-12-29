package com.example.data.csv

import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal

data class CsvResidentRow(
    val nik: String,
    val namaLengkap: String,
    val nomorKk: String,
    val nomorRumah: String,
    val alamat: String,
    val statusRumah: String,
    val tempatLahir: String,
    val tanggalLahir: String,
    val jenisKelamin: String,
    val agama: String,
    val statusPerkawinan: String,
    val pekerjaan: String,
    val statusDalamKeluarga: String,
    val statusTinggal: String,
    val lansia: Boolean = false,
    val balitaPosyandu: Boolean = false,
    val disabilitas: Boolean = false,
    val penerimaBansos: Boolean = false,
    val jenisBansos: String = "",
    val catatanKhusus: String = ""
)

object CsvHelper {
    private const val UTF8_BOM = "\uFEFF"

    private val residentHeaders = listOf(
        "nik",
        "nama_lengkap",
        "nomor_kk",
        "nomor_rumah",
        "alamat",
        "status_rumah",
        "tempat_lahir",
        "tanggal_lahir",
        "jenis_kelamin",
        "agama",
        "status_perkawinan",
        "pekerjaan",
        "status_dalam_keluarga",
        "status_tinggal",
        "lansia",
        "balita_posyandu",
        "disabilitas",
        "penerima_bansos",
        "jenis_bansos",
        "catatan_khusus"
    )

    private val householdHeaders = listOf(
        "nomor_kk",
        "kepala_keluarga",
        "nomor_rumah",
        "alamat",
        "status_rumah",
        "jumlah_anggota"
    )

    fun exportResidentsCsv(
        residents: List<Resident>,
        households: List<Household>
    ): String {
        val householdByKkId = households.associateBy { it.id }
        val householdByNomorKk = households.associateBy { it.nomorKk }
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(residentHeaders.joinToString(","))

        residents.forEach { r ->
            val kk = householdByKkId[r.kkId] ?: householdByNomorKk[r.nomorKk]
            val row = listOf(
                r.nik,
                r.namaLengkap,
                r.nomorKk,
                r.nomorRumah.ifBlank { kk?.nomorRumah.orEmpty() },
                kk?.alamat.orEmpty(),
                kk?.statusRumah ?: StatusRumah.MILIK_SENDIRI.label,
                r.tempatLahir,
                r.tanggalLahir,
                r.jenisKelamin,
                r.agama,
                r.statusPerkawinan,
                r.pekerjaan,
                r.statusDalamKeluarga,
                r.statusTinggal,
                if (r.lansia) "Ya" else "Tidak",
                if (r.balitaPosyandu) "Ya" else "Tidak",
                if (r.disabilitas) "Ya" else "Tidak",
                if (r.penerimaBansos) "Ya" else "Tidak",
                if (r.penerimaBansos) r.jenisBansos else "",
                r.catatanKhusus
            ).joinToString(",") { escapeCsvCell(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun exportHouseholdsCsv(
        households: List<Household>,
        residents: List<Resident>
    ): String {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(householdHeaders.joinToString(","))
        households.forEach { kk ->
            val memberCount = residents.count {
                (it.kkId.isNotBlank() && it.kkId == kk.id) || it.nomorKk == kk.nomorKk
            }
            val row = listOf(
                kk.nomorKk,
                kk.kepalaKeluarga,
                kk.nomorRumah,
                kk.alamat,
                kk.statusRumah,
                memberCount.toString()
            ).joinToString(",") { escapeCsvCell(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun generateImportTemplateCsv(): String {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(residentHeaders.joinToString(","))
        sb.appendLine(
            listOf(
                "3271041205850001",
                "Contoh Budi Santoso",
                "3271041205850001",
                "05",
                "Jl. Pasir Kuda No. 05 RT 02 RW 08",
                "Milik Sendiri",
                "Bogor",
                "12-05-1985",
                "Laki-laki",
                "Islam",
                "Kawin",
                "Wiraswasta",
                "Kepala Keluarga",
                "Tetap",
                "Tidak",
                "Tidak",
                "Tidak",
                "Ya",
                "BPNT / Sembako",
                "KPM BPNT"
            ).joinToString(",") { escapeCsvCell(it) }
        )
        sb.appendLine(
            listOf(
                "3271045507880002",
                "Contoh Dewi Lestari",
                "3271041205850001",
                "05",
                "Jl. Pasir Kuda No. 05 RT 02 RW 08",
                "Milik Sendiri",
                "Bandung",
                "15-07-1988",
                "Perempuan",
                "Islam",
                "Kawin",
                "Ibu Rumah Tangga",
                "Istri",
                "Tetap",
                "Tidak",
                "Tidak",
                "Tidak",
                "Tidak",
                "",
                ""
            ).joinToString(",") { escapeCsvCell(it) }
        )
        return sb.toString()
    }

    fun parseImportCsv(rawCsv: String): List<CsvResidentRow> {
        val cleaned = rawCsv.removePrefix(UTF8_BOM).trim()
        if (cleaned.isBlank()) return emptyList()

        val lines = splitCsvLines(cleaned)
        if (lines.isEmpty()) return emptyList()

        val firstLine = lines.first()
        val delimiter = detectDelimiter(firstLine)
        val headerCells = parseCsvRow(firstLine, delimiter).map { normalizeHeader(it) }

        val hasHeader = headerCells.any {
            it.contains("nik") || it.contains("nama") || it.contains("kk")
        }

        val dataLines = if (hasHeader) lines.drop(1) else lines
        val colIndex = if (hasHeader) {
            headerCells.withIndex().associate { (idx, name) -> name to idx }
        } else {
            residentHeaders.withIndex().associate { (idx, name) -> name to idx }
        }

        fun cell(row: List<String>, vararg aliases: String, fallbackIdx: Int): String {
            for (alias in aliases) {
                val exact = colIndex[alias]
                if (exact != null && exact in row.indices) return row[exact].trim()
                val partial = colIndex.entries.firstOrNull { it.key.contains(alias) }?.value
                if (partial != null && partial in row.indices) return row[partial].trim()
            }
            return if (!hasHeader && fallbackIdx in row.indices) row[fallbackIdx].trim() else ""
        }

        return dataLines.mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val row = parseCsvRow(line, delimiter)
            val nik = cell(row, "nik", fallbackIdx = 0).take(30)
            val nama = cell(row, "nama_lengkap", "nama", fallbackIdx = 1).take(120)
            val nomorKk = cell(row, "nomor_kk", "no_kk", "kk", fallbackIdx = 2).take(30)

            if (nik.isBlank() || nama.isBlank() || nomorKk.isBlank()) {
                return@mapNotNull null
            }

            val penerimaBansos = parseCsvBoolean(cell(row, "penerima_bansos", "bansos", fallbackIdx = 17))
            val jenisBansos = cell(row, "jenis_bansos", "program_bansos", fallbackIdx = 18).take(60)

            CsvResidentRow(
                nik = nik,
                namaLengkap = nama,
                nomorKk = nomorKk,
                nomorRumah = cell(row, "nomor_rumah", "no_rumah", "rumah", fallbackIdx = 3).ifBlank { "-" }.take(40),
                alamat = cell(row, "alamat", fallbackIdx = 4).take(250),
                statusRumah = StatusRumah.fromLabel(cell(row, "status_rumah", fallbackIdx = 5)).label,
                tempatLahir = cell(row, "tempat_lahir", fallbackIdx = 6).take(80),
                tanggalLahir = cell(row, "tanggal_lahir", "tgl_lahir", fallbackIdx = 7).take(30),
                jenisKelamin = JenisKelamin.fromLabel(cell(row, "jenis_kelamin", "jk", "kelamin", fallbackIdx = 8)).label,
                agama = cell(row, "agama", fallbackIdx = 9).ifBlank { "Islam" }.take(40),
                statusPerkawinan = cell(row, "status_perkawinan", "perkawinan", fallbackIdx = 10).ifBlank { "Belum Kawin" }.take(40),
                pekerjaan = cell(row, "pekerjaan", fallbackIdx = 11).take(80),
                statusDalamKeluarga = cell(row, "status_dalam_keluarga", "hubungan", "status_keluarga", fallbackIdx = 12).ifBlank { "Anggota Keluarga" }.take(50),
                statusTinggal = StatusTinggal.fromLabel(cell(row, "status_tinggal", "tinggal", fallbackIdx = 13)).label,
                lansia = parseCsvBoolean(cell(row, "lansia", fallbackIdx = 14)),
                balitaPosyandu = parseCsvBoolean(cell(row, "balita_posyandu", "balita", "posyandu", fallbackIdx = 15)),
                disabilitas = parseCsvBoolean(cell(row, "disabilitas", "difabel", fallbackIdx = 16)),
                penerimaBansos = penerimaBansos || jenisBansos.isNotBlank(),
                jenisBansos = if (penerimaBansos || jenisBansos.isNotBlank()) jenisBansos else "",
                catatanKhusus = cell(row, "catatan_khusus", "catatan_prioritas", "keterangan", fallbackIdx = 19).take(200)
            )
        }
    }

    private fun parseCsvBoolean(raw: String): Boolean {
        val v = raw.trim().lowercase()
        return v == "ya" || v == "y" || v == "true" || v == "1" || v == "aktif" || v == "iya"
    }

    private fun normalizeHeader(header: String): String =
        header.trim().lowercase()
            .replace(" ", "_")
            .replace("-", "_")
            .replace(".", "")

    private fun detectDelimiter(headerLine: String): Char {
        val commaCount = headerLine.count { it == ',' }
        val semiCount = headerLine.count { it == ';' }
        return if (semiCount > commaCount) ';' else ','
    }

    private fun escapeCsvCell(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace("\n", " ")
        return if (cleaned.contains(',') || cleaned.contains('"') || cleaned.contains(';')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    private fun splitCsvLines(content: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < content.length && content[i + 1] == '"') {
                        current.append("\"\"")
                        i++
                    } else {
                        inQuotes = !inQuotes
                        current.append(ch)
                    }
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < content.length && content[i + 1] == '\n') {
                        i++
                    }
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return result
    }

    private fun parseCsvRow(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cells.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        cells.add(current.toString())
        return cells
    }
}
