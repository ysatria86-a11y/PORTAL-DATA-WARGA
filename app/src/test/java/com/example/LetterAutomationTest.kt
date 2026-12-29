package com.example

import com.example.data.model.CoverLetter
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSignatureHelper
import com.example.data.model.LetterSignerAuthority
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.ui.screens.filterLettersList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LetterAutomationTest {

    private fun baseDraft(): CoverLetter = CoverLetter(
        id = "l1",
        residentId = "r1",
        nomorSurat = "001/RT02-RW08/XI/2026",
        jenisSurat = LetterType.SKCK.label,
        nik = "3271041205910001",
        nomorKk = "3271040101100001",
        namaWarga = "Ahmad Fauzi",
        tempatTanggalLahir = "Bogor, 12-05-1991",
        jenisKelamin = "Laki-laki",
        agama = "Islam",
        statusPerkawinan = "Kawin",
        pekerjaan = "Karyawan Swasta",
        alamat = "Jl. Pasir Kuda No. 12A, RT 02 RW 08",
        keperluan = "Melengkapi persyaratan SKCK di Polres Bogor Kota",
        tanggalSurat = "23 November 2026",
        penandatanganNama = "H. Dede Suryana",
        penandatanganJabatan = "Ketua RT 02 / RW 08"
    )

    @Test
    fun `all 11 required letter templates are available with hints and default body`() {
        assertEquals(11, LetterType.entries.size)
        val labels = LetterType.entries.map { it.label }.toSet()
        listOf(
            "Surat Pengantar KTP",
            "Surat Pengantar KK",
            "Surat Keterangan Domisili",
            "Surat Keterangan Tidak Mampu",
            "Surat Keterangan Usaha",
            "Surat Pengantar SKCK",
            "Surat Keterangan Kelahiran",
            "Surat Keterangan Kematian",
            "Surat Keterangan Pindah",
            "Surat Keterangan Belum Menikah",
            "Surat Pengantar Umum"
        ).forEach { required ->
            assertTrue("Template wajib hilang: $required", labels.contains(required))
        }
        LetterType.entries.forEach { type ->
            assertTrue(type.requiredDocsHint.isNotBlank())
            assertTrue(type.defaultBodyTemplate.isNotBlank())
        }
    }

    @Test
    fun `generateNextLetterNumber increments highest existing sequence with Roman month and custom region code`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 23)
        }
        val first = LetterSignatureHelper.generateNextLetterNumber(emptyList(), cal, "RT02-RW08")
        assertEquals("001/RT02-RW08/XI/2026", first)

        val existing = listOf(
            baseDraft().copy(nomorSurat = "001/RT02-RW08/X/2026"),
            baseDraft().copy(nomorSurat = "004/RT02-RW08/XI/2026")
        )
        val next = LetterSignatureHelper.generateNextLetterNumber(existing, cal, "RT05-RW03")
        assertEquals("005/RT05-RW03/XI/2026", next)
    }

    @Test
    fun `buildSignatureCode is deterministic SHA-256 format with RT02 prefix`() {
        val code1 = LetterSignatureHelper.buildSignatureCode(
            nomorSurat = "001/RT02-RW08/XI/2026",
            nik = "3271041205910001",
            jenisSurat = LetterType.SKCK.label,
            penandatanganNama = "H. Dede Suryana",
            signedAtMillis = 1795400000000L
        )
        val code2 = LetterSignatureHelper.buildSignatureCode(
            nomorSurat = "001/RT02-RW08/XI/2026",
            nik = "3271041205910001",
            jenisSurat = LetterType.SKCK.label,
            penandatanganNama = "H. Dede Suryana",
            signedAtMillis = 1795400000000L
        )
        assertEquals(code1, code2)
        assertTrue(Regex("^RT02-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}$").matches(code1))
    }

    @Test
    fun `createSignedSnapshot approves and populates QR payload, while pending or rejected letters fail verification`() {
        val signed = LetterSignatureHelper.createSignedSnapshot(
            draft = baseDraft(),
            signedAtMillis = 1795400000000L
        )
        val draftOnly = baseDraft().copy(
            id = "l2",
            nomorSurat = "002/RT02-RW08/XI/2026",
            signedDigital = false,
            statusPersetujuan = LetterApprovalStatus.MENUNGGU.label
        )
        val rejectedEvenIfCode = signed.copy(
            id = "l3",
            nomorSurat = "003/RT02-RW08/XI/2026",
            signatureCode = "RT02-DEAD-BEEF-0003",
            statusPersetujuan = LetterApprovalStatus.DITOLAK.label
        )
        val archive = listOf(signed, draftOnly, rejectedEvenIfCode)

        assertTrue(signed.signedDigital)
        assertEquals(LetterApprovalStatus.DISETUJUI, signed.approvalStatusEnum())
        assertTrue(signed.qrPayload.contains("KODE:${signed.signatureCode}"))

        val byCode = LetterSignatureHelper.verifyLetter(archive, signed.signatureCode.lowercase())
        assertNotNull(byCode)
        assertEquals("l1", byCode?.id)

        val byQrPayload = LetterSignatureHelper.verifyLetter(archive, signed.qrPayload)
        assertNotNull(byQrPayload)
        assertEquals("Ahmad Fauzi", byQrPayload?.namaWarga)

        val byNumber = LetterSignatureHelper.verifyLetter(archive, "001/RT02-RW08/XI/2026")
        assertNotNull(byNumber)

        assertNull(LetterSignatureHelper.verifyLetter(archive, "002/RT02-RW08/XI/2026"))
        assertNull(LetterSignatureHelper.verifyLetter(archive, "RT02-DEAD-BEEF-0003"))
    }

    @Test
    fun `filterLettersList filters by letter type, approval status, online submission mode, and query`() {
        val l1 = LetterSignatureHelper.createSignedSnapshot(
            baseDraft().copy(modePengajuan = LetterSubmissionMode.PENGURUS.label),
            1795400000000L
        )
        val l2 = baseDraft().copy(
            id = "l2",
            nomorSurat = "002/RT02-RW08/XI/2026",
            jenisSurat = LetterType.USAHA.label,
            namaWarga = "Siti Aminah",
            nik = "3271044508880002",
            keperluan = "Pengajuan surat keterangan usaha warung sembako",
            modePengajuan = LetterSubmissionMode.ONLINE_WARGA.label,
            statusPersetujuan = LetterApprovalStatus.MENUNGGU.label,
            signedDigital = false
        )
        val all = listOf(l1, l2)

        assertEquals(2, filterLettersList(all, "", null).size)
        assertEquals(listOf("l2"), filterLettersList(all, "", LetterType.USAHA).map { it.id })
        assertEquals(
            listOf("l2"),
            filterLettersList(all, "", null, approvalStatus = LetterApprovalStatus.MENUNGGU).map { it.id }
        )
        assertEquals(
            listOf("l2"),
            filterLettersList(all, "", null, onlineOnly = true).map { it.id }
        )
        assertEquals(listOf("l1"), filterLettersList(all, l1.signatureCode, null).map { it.id })
        assertEquals(listOf("l2"), filterLettersList(all, "warung sembako", null).map { it.id })
    }

    @Test
    fun `LetterTemplateConfig renders editable local Kop, placeholders, authority scope, and non-impersonation disclaimer`() {
        val customConfig = LetterTemplateConfig(
            rtLabel = "RT 04",
            rwLabel = "RW 11",
            kelurahan = "Kelurahan Ciomas",
            kecamatan = "Kecamatan Ciomas",
            kota = "Kabupaten Bogor",
            kodeSuratWilayah = "RT04-RW11",
            namaKetuaRt = "Bpk. Slamet Riyadi",
            namaSekretarisRt = "Ibu Kartini",
            customTemplates = mapOf(
                LetterType.USAHA.name to "Pengurus {RT_RW} {KELURAHAN}, {KECAMATAN}, {KOTA}, menerangkan {NAMA} memiliki usaha untuk {KEPERLUAN}."
            )
        )

        val rendered = customConfig.renderBody(
            type = LetterType.USAHA,
            namaWarga = "Budi Santoso",
            keperluan = "Pengajuan KUR UMKM"
        )
        assertTrue(rendered.contains("RT 04 RW 11"))
        assertTrue(rendered.contains("Kelurahan Ciomas"))
        assertTrue(rendered.contains("Budi Santoso"))
        assertTrue(rendered.contains("Pengajuan KUR UMKM"))

        assertEquals(
            "a.n. Ketua RT • Sekretaris RT 04 RW 11",
            LetterSignerAuthority.SEKRETARIS_AN.defaultJabatan(customConfig)
        )
        assertEquals("Ibu Kartini", LetterSignerAuthority.SEKRETARIS_AN.defaultNama(customConfig))

        val disclaimer = customConfig.catatanKewenangan.lowercase()
        assertTrue(disclaimer.contains("tingkat rt"))
        assertTrue(disclaimer.contains("bukan dokumen resmi"))
        assertFalse(customConfig.kopLine1().contains("KEPOLISIAN"))
        assertFalse(customConfig.kopLine1().contains("DISDUKCAPIL"))
    }

    @Test
    fun `LetterType fromLabel and CoverLetter toShareText handle legacy aliases and complete metadata`() {
        assertEquals(LetterType.DOMISILI, LetterType.fromLabel("Surat Domisili"))
        assertEquals(LetterType.SKTM, LetterType.fromLabel("SKTM"))
        assertEquals(LetterType.KTP, LetterType.fromLabel("Pengantar KTP"))
        assertEquals(LetterType.USAHA, LetterType.fromLabel("Surat Keterangan Usaha"))
        assertEquals(LetterType.KTP, LetterType.fromLabel(null))

        val signed = LetterSignatureHelper.createSignedSnapshot(baseDraft(), 1795400000000L)
        val shareText = signed.toShareText()
        assertTrue(shareText.contains("001/RT02-RW08/XI/2026"))
        assertTrue(shareText.contains("Ahmad Fauzi"))
        assertTrue(shareText.contains("DISAHKAN SECARA DIGITAL"))
        assertTrue(shareText.contains(signed.signatureCode))
        assertTrue(shareText.contains("Catatan Kewenangan:"))
    }
}
