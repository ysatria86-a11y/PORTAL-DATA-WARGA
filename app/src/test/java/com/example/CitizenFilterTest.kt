package com.example.ui.screens

import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.Resident
import com.example.data.model.StatusTinggal
import com.example.ui.viewmodel.FilterState
import org.junit.Assert.assertEquals
import org.junit.Test

class CitizenFilterTest {

    private val households = listOf(
        Household(
            id = "kk1",
            nomorKk = "3271041203120001",
            kepalaKeluarga = "Budi Santoso",
            nomorRumah = "A-01"
        ),
        Household(
            id = "kk2",
            nomorKk = "3271041203120002",
            kepalaKeluarga = "Siti Rahmawati",
            nomorRumah = "B-07"
        )
    )

    private val residents = listOf(
        Resident(
            id = "r1",
            kkId = "kk1",
            nomorKk = "3271041203120001",
            nomorRumah = "A-01",
            nik = "3271040101850001",
            namaLengkap = "Budi Santoso",
            jenisKelamin = "Laki-laki",
            statusTinggal = "Tetap"
        ),
        Resident(
            id = "r2",
            kkId = "kk2",
            nomorKk = "3271041203120002",
            nomorRumah = "B-07",
            nik = "3271040506900002",
            namaLengkap = "Siti Rahmawati",
            jenisKelamin = "Perempuan",
            statusTinggal = "Sementara"
        ),
        Resident(
            id = "r3",
            kkId = "kk1",
            nomorKk = "3271041203120001",
            nomorRumah = "A-01",
            nik = "3271041112050003",
            namaLengkap = "Rani Santoso",
            jenisKelamin = "Perempuan",
            statusTinggal = "Tetap"
        )
    )

    @Test
    fun searchByName_matchesCaseInsensitiveSubstring() {
        val result = filterCitizensList(
            residents = residents,
            kkById = households.associateBy { it.id },
            kkByNo = households.associateBy { it.nomorKk },
            filter = FilterState(searchQuery = "santoso")
        )
        assertEquals(listOf("Budi Santoso", "Rani Santoso"), result.map { it.namaLengkap })
    }

    @Test
    fun searchByNameAndFilters_appliesGenderAndStatusFilterTogether() {
        val result = filterCitizensList(
            residents = residents,
            kkById = households.associateBy { it.id },
            kkByNo = households.associateBy { it.nomorKk },
            filter = FilterState(
                searchQuery = "siti",
                statusTinggal = StatusTinggal.SEMENTARA,
                jenisKelamin = JenisKelamin.PEREMPUAN
            )
        )
        assertEquals(1, result.size)
        assertEquals("Siti Rahmawati", result.first().namaLengkap)
    }

    @Test
    fun emptyQuery_returnsAllResidents() {
        val result = filterCitizensList(
            residents = residents,
            kkById = households.associateBy { it.id },
            kkByNo = households.associateBy { it.nomorKk },
            filter = FilterState()
        )
        assertEquals(3, result.size)
    }
}
