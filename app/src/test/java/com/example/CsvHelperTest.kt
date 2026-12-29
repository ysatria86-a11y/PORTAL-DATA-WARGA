package com.example

import com.example.data.csv.CsvHelper
import com.example.data.model.Household
import com.example.data.model.Resident
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvHelperTest {

    @Test
    fun exportAndReimportResidents_roundTripsCorrectly() {
        val kk = Household(
            id = "kk1",
            nomorKk = "3271041205850001",
            kepalaKeluarga = "Hendra Wijaya",
            alamat = "Jl. Pasir Kuda No. 04, RT 02 RW 08",
            nomorRumah = "04",
            statusRumah = "Milik Sendiri"
        )
        val resident = Resident(
            id = "r1",
            kkId = "kk1",
            nomorKk = "3271041205850001",
            nomorRumah = "04",
            nik = "3271041205850001",
            namaLengkap = "Hendra Wijaya",
            tempatLahir = "Bogor",
            tanggalLahir = "12-05-1985",
            jenisKelamin = "Laki-laki",
            agama = "Islam",
            statusPerkawinan = "Kawin",
            pekerjaan = "Karyawan Swasta",
            statusDalamKeluarga = "Kepala Keluarga",
            statusTinggal = "Tetap",
            lansia = true,
            balitaPosyandu = false,
            disabilitas = true,
            penerimaBansos = true,
            jenisBansos = "PKH",
            catatanKhusus = "Lansia prioritas Posbindu"
        )

        val csv = CsvHelper.exportResidentsCsv(listOf(resident), listOf(kk))
        assertTrue(csv.startsWith("\uFEFF"))

        val parsed = CsvHelper.parseImportCsv(csv)
        assertEquals(1, parsed.size)
        val row = parsed.first()
        assertEquals("3271041205850001", row.nik)
        assertEquals("Hendra Wijaya", row.namaLengkap)
        assertEquals("Jl. Pasir Kuda No. 04, RT 02 RW 08", row.alamat)
        assertEquals("Milik Sendiri", row.statusRumah)
        assertEquals("Tetap", row.statusTinggal)
        assertTrue(row.lansia)
        assertTrue(!row.balitaPosyandu)
        assertTrue(row.disabilitas)
        assertTrue(row.penerimaBansos)
        assertEquals("PKH", row.jenisBansos)
        assertEquals("Lansia prioritas Posbindu", row.catatanKhusus)
    }

    @Test
    fun parseSemicolonDelimitedExcelCsv_handlesIndonesianHeadersAndLegacyRows() {
        val raw = """
            nik;nama_lengkap;nomor_kk;nomor_rumah;status_rumah;jenis_kelamin;status_tinggal
            3201020511910008;Ahmad Fauzi;3271040511910003;12A;Kontrak;Laki-laki;Sementara
            3201024804930005;Lestari Wulandari;3271040511910003;12A;Kontrak;P;Sementara
        """.trimIndent()

        val parsed = CsvHelper.parseImportCsv(raw)
        assertEquals(2, parsed.size)
        assertEquals("Ahmad Fauzi", parsed[0].namaLengkap)
        assertEquals("Kontrak", parsed[0].statusRumah)
        assertEquals("Perempuan", parsed[1].jenisKelamin)
        assertEquals("Sementara", parsed[1].statusTinggal)
        assertTrue(!parsed[0].lansia)
        assertTrue(!parsed[0].penerimaBansos)
        assertEquals("", parsed[0].jenisBansos)
    }
}
