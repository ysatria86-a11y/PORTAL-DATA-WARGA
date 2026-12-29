package com.example

import com.example.data.model.Household
import com.example.data.model.KlasifikasiKategori
import com.example.data.model.Resident
import com.example.ui.screens.filterKlasifikasiResidents
import com.example.ui.viewmodel.FilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KlasifikasiFilterTest {

    private val households = listOf(
        Household(id = "kk1", nomorKk = "3271041203120001", kepalaKeluarga = "Hendra", nomorRumah = "04"),
        Household(id = "kk2", nomorKk = "3271041203120002", kepalaKeluarga = "Siti", nomorRumah = "09")
    )

    private val residents = listOf(
        Resident(
            id = "r1",
            kkId = "kk1",
            nomorKk = "3271041203120001",
            nomorRumah = "04",
            nik = "3271041205800001",
            namaLengkap = "Hendra Wijaya"
        ),
        Resident(
            id = "r2",
            kkId = "kk1",
            nomorKk = "3271041203120001",
            nomorRumah = "04",
            nik = "3271041402230001",
            namaLengkap = "Zaydan Alfarizi",
            balitaPosyandu = true,
            catatanKhusus = "Posyandu Melati"
        ),
        Resident(
            id = "r3",
            kkId = "kk2",
            nomorKk = "3271041203120002",
            nomorRumah = "09",
            nik = "3271040304540001",
            namaLengkap = "Maman Suparman",
            lansia = true,
            disabilitas = true,
            penerimaBansos = true,
            jenisBansos = "PKH"
        )
    )

    @Test
    fun onlyPriority_hidesResidentsWithoutTagsAndFiltersByCategory() {
        val kkById = households.associateBy { it.id }
        val kkByNo = households.associateBy { it.nomorKk }

        val allPriority = filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = FilterState(),
            onlyPriority = true
        )
        assertEquals(listOf("Zaydan Alfarizi", "Maman Suparman"), allPriority.map { it.namaLengkap })

        val onlyLansia = filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = FilterState(klasifikasiKategori = KlasifikasiKategori.LANSIA),
            onlyPriority = true
        )
        assertEquals(listOf("Maman Suparman"), onlyLansia.map { it.namaLengkap })

        val onlyBalita = filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = FilterState(klasifikasiKategori = KlasifikasiKategori.BALITA_POSYANDU),
            onlyPriority = true
        )
        assertEquals(listOf("Zaydan Alfarizi"), onlyBalita.map { it.namaLengkap })
    }

    @Test
    fun onlyPriorityFalse_showsAllResidentsSoStaffCanTagAnyone() {
        val kkById = households.associateBy { it.id }
        val kkByNo = households.associateBy { it.nomorKk }

        val allResidents = filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = FilterState(),
            onlyPriority = false
        )
        assertEquals(3, allResidents.size)

        val searchBansos = filterKlasifikasiResidents(
            residents = residents,
            kkById = kkById,
            kkByNo = kkByNo,
            filter = FilterState(searchQuery = "pkh"),
            onlyPriority = false
        )
        assertEquals(listOf("Maman Suparman"), searchBansos.map { it.namaLengkap })
    }

    @Test
    fun residentModel_priorityHelpersWorkProperly() {
        assertFalse(residents[0].hasSpecialClassification())
        assertTrue(residents[1].hasSpecialClassification())
        assertEquals(listOf(KlasifikasiKategori.BALITA_POSYANDU), residents[1].activeKlasifikasiList())
        assertEquals(
            listOf(
                KlasifikasiKategori.LANSIA,
                KlasifikasiKategori.DISABILITAS,
                KlasifikasiKategori.PENERIMA_BANSOS
            ),
            residents[2].activeKlasifikasiList()
        )
    }
}
