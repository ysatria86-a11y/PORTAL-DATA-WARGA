package com.example

import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.ui.screens.filterAnnouncementsList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementFilterTest {

    private val sampleItems = listOf(
        Announcement(
            id = "a1",
            judul = "Kerja Bakti Selokan Utama",
            isi = "Gotong royong pembersihan selokan dan fogging DBD.",
            kategori = AnnouncementCategory.KERJA_BAKTI.label,
            tanggalAgenda = "Minggu, 01 Des 2026",
            waktuAgenda = "07:00 WIB",
            lokasi = "Pos Kamling RT 02",
            penanggungJawab = "Seksi Kebersihan",
            pinned = true
        ),
        Announcement(
            id = "a2",
            judul = "Jadwal Posyandu Melati RW 08",
            isi = "Timbang balita, vitamin A, dan Posbindu Lansia.",
            kategori = AnnouncementCategory.POSYANDU.label,
            tanggalAgenda = "Rabu, 04 Des 2026",
            waktuAgenda = "08:30 WIB",
            lokasi = "Balai Posyandu Melati",
            penanggungJawab = "Kader Posyandu",
            pinned = false
        ),
        Announcement(
            id = "a3",
            judul = "Rapat Bulanan Pengurus RT",
            isi = "Pembahasan laporan kas dan jadwal ronda sektor 2.",
            kategori = AnnouncementCategory.RAPAT_RT.label,
            tanggalAgenda = "Sabtu, 07 Des 2026",
            waktuAgenda = "19:30 WIB",
            lokasi = "Balai RT 02",
            penanggungJawab = "Ketua RT 02",
            pinned = false
        ),
        Announcement(
            id = "a4",
            judul = "Siaga Cuaca Ekstrem & Listrik",
            isi = "Waspada hujan lebat dan angin kencang sore hari.",
            kategori = AnnouncementCategory.DARURAT.label,
            tanggalAgenda = "Siaga Minggu Ini",
            waktuAgenda = "24 Jam",
            lokasi = "Seluruh Gang RT 02",
            penanggungJawab = "Seksi Keamanan",
            pinned = true
        )
    )

    @Test
    fun `filterAnnouncementsList returns all items when query empty and category null`() {
        val result = filterAnnouncementsList(sampleItems, "", null)
        assertEquals(4, result.size)
    }

    @Test
    fun `filterAnnouncementsList filters accurately by category`() {
        val posyandu = filterAnnouncementsList(sampleItems, "", AnnouncementCategory.POSYANDU)
        assertEquals(listOf("a2"), posyandu.map { it.id })

        val darurat = filterAnnouncementsList(sampleItems, "", AnnouncementCategory.DARURAT)
        assertEquals(listOf("a4"), darurat.map { it.id })
    }

    @Test
    fun `filterAnnouncementsList searches judul, isi, lokasi, and penanggungJawab case-insensitively`() {
        val byLocation = filterAnnouncementsList(sampleItems, "balai posyandu", null)
        assertEquals(listOf("a2"), byLocation.map { it.id })

        val byPic = filterAnnouncementsList(sampleItems, "keamanan", null)
        assertEquals(listOf("a4"), byPic.map { it.id })

        val byContent = filterAnnouncementsList(sampleItems, "fogging", AnnouncementCategory.KERJA_BAKTI)
        assertEquals(listOf("a1"), byContent.map { it.id })
    }

    @Test
    fun `AnnouncementCategory fromLabel handles labels, short labels, and defaults safely`() {
        assertEquals(AnnouncementCategory.KERJA_BAKTI, AnnouncementCategory.fromLabel("Kerja Bakti"))
        assertEquals(AnnouncementCategory.DARURAT, AnnouncementCategory.fromLabel("Info Darurat"))
        assertEquals(AnnouncementCategory.DARURAT, AnnouncementCategory.fromLabel("Darurat"))
        assertEquals(AnnouncementCategory.UMUM, AnnouncementCategory.fromLabel("Tidak Dikenal"))
        assertEquals(AnnouncementCategory.UMUM, AnnouncementCategory.fromLabel(null))
    }

    @Test
    fun `toShareText includes category, title, schedule, location, and RT signature`() {
        val text = sampleItems.first().toShareText()
        assertTrue(text.contains("[KERJA BAKTI]"))
        assertTrue(text.contains("Kerja Bakti Selokan Utama"))
        assertTrue(text.contains("Minggu, 01 Des 2026 • 07:00 WIB"))
        assertTrue(text.contains("Lokasi: Pos Kamling RT 02"))
        assertTrue(text.contains("Koordinator: Seksi Kebersihan"))
        assertTrue(text.contains("RT 02 RW 08 Pasir Kuda"))
    }
}
