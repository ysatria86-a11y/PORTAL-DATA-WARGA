package com.example

import com.example.data.model.AgeGroup
import com.example.data.model.JenisKelamin
import com.example.data.model.Resident
import com.example.data.model.ResidentAgeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class AgeDistributionTest {

    private fun fixedCalendar(year: Int, monthOneBased: Int, day: Int): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }

    @Test
    fun parseAgeYears_handlesMultipleFormatsAndBirthdayBoundary() {
        val ref = fixedCalendar(2026, 11, 23)
        assertEquals(3, ResidentAgeUtils.parseAgeYears("14-02-2023", ref))
        assertEquals(2, ResidentAgeUtils.parseAgeYears("30-11-2023", ref))
        assertEquals(46, ResidentAgeUtils.parseAgeYears("1980-05-12", ref))
        assertEquals(72, ResidentAgeUtils.parseAgeYears("03/04/1954", ref))
        assertNull(ResidentAgeUtils.parseAgeYears("", ref))
        assertNull(ResidentAgeUtils.parseAgeYears("invalid-date", ref))
    }

    @Test
    fun calculateDistribution_groupsResidentsAndTracksGenderAndUnknowns() {
        val ref = fixedCalendar(2026, 11, 23)
        val residents = listOf(
            Resident(id = "1", namaLengkap = "Balita A", tanggalLahir = "14-02-2023", jenisKelamin = JenisKelamin.LAKI_LAKI.label),
            Resident(id = "2", namaLengkap = "Anak B", tanggalLahir = "10-01-2017", jenisKelamin = JenisKelamin.PEREMPUAN.label),
            Resident(id = "3", namaLengkap = "Remaja C", tanggalLahir = "07-03-2010", jenisKelamin = JenisKelamin.LAKI_LAKI.label),
            Resident(id = "4", namaLengkap = "Muda D", tanggalLahir = "15-06-2002", jenisKelamin = JenisKelamin.PEREMPUAN.label),
            Resident(id = "5", namaLengkap = "Dewasa E", tanggalLahir = "12-05-1980", jenisKelamin = JenisKelamin.LAKI_LAKI.label),
            Resident(id = "6", namaLengkap = "Lansia F", tanggalLahir = "03-04-1954", jenisKelamin = JenisKelamin.LAKI_LAKI.label),
            Resident(id = "7", namaLengkap = "Tanpa Tanggal", tanggalLahir = "", jenisKelamin = JenisKelamin.PEREMPUAN.label)
        )

        val (buckets, unknownCount) = ResidentAgeUtils.calculateDistribution(residents, ref)
        val byGroup = buckets.associateBy { it.group }

        assertEquals(1, unknownCount)
        assertEquals(1, byGroup[AgeGroup.BALITA]?.count)
        assertEquals(1, byGroup[AgeGroup.BALITA]?.maleCount)
        assertEquals(1, byGroup[AgeGroup.ANAK]?.count)
        assertEquals(1, byGroup[AgeGroup.ANAK]?.femaleCount)
        assertEquals(1, byGroup[AgeGroup.REMAJA]?.count)
        assertEquals(1, byGroup[AgeGroup.DEWASA_MUDA]?.count)
        assertEquals(1, byGroup[AgeGroup.DEWASA]?.count)
        assertEquals(1, byGroup[AgeGroup.LANSIA]?.count)
    }
}
