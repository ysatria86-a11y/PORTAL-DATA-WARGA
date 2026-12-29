package com.example.data.validation

import com.example.data.model.Household
import com.example.data.model.Resident

data class FieldValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object IdentityValidator {
    const val REQUIRED_ID_LENGTH = 16
    private val SIXTEEN_DIGITS_REGEX = Regex("^\\d{16}$")
    private val DATE_DD_MM_YYYY_REGEX = Regex("^(\\d{2})-(\\d{2})-(\\d{4})$")

    fun normalizeDigits(input: String): String =
        input.filter { it.isDigit() }.take(REQUIRED_ID_LENGTH)

    fun validateNomorKk(
        rawNomorKk: String,
        existingHouseholds: List<Household> = emptyList(),
        editingHouseholdId: String? = null
    ): FieldValidationResult {
        val value = rawNomorKk.trim()
        return when {
            value.isEmpty() -> FieldValidationResult(false, "Nomor KK wajib diisi.")
            !value.all { it.isDigit() } -> FieldValidationResult(false, "Nomor KK hanya boleh berisi angka 0-9.")
            value.length != REQUIRED_ID_LENGTH -> FieldValidationResult(
                false,
                "Nomor KK harus tepat 16 digit (saat ini ${value.length}/16 digit)."
            )
            !SIXTEEN_DIGITS_REGEX.matches(value) -> FieldValidationResult(false, "Format Nomor KK tidak valid.")
            existingHouseholds.any { it.nomorKk.trim() == value && it.id != editingHouseholdId } ->
                FieldValidationResult(false, "Nomor KK $value sudah terdaftar.")
            else -> FieldValidationResult(true)
        }
    }

    fun validateNik(
        rawNik: String,
        existingResidents: List<Resident> = emptyList(),
        editingResidentId: String? = null
    ): FieldValidationResult {
        val value = rawNik.trim()
        return when {
            value.isEmpty() -> FieldValidationResult(false, "NIK wajib diisi.")
            !value.all { it.isDigit() } -> FieldValidationResult(false, "NIK hanya boleh berisi angka 0-9.")
            value.length != REQUIRED_ID_LENGTH -> FieldValidationResult(
                false,
                "NIK harus tepat 16 digit (saat ini ${value.length}/16 digit)."
            )
            !SIXTEEN_DIGITS_REGEX.matches(value) -> FieldValidationResult(false, "Format NIK tidak valid.")
            existingResidents.any { it.nik.trim() == value && it.id != editingResidentId } ->
                FieldValidationResult(false, "NIK $value sudah terdaftar pada data warga.")
            else -> FieldValidationResult(true)
        }
    }

    fun validateCitizenNomorKk(rawNomorKk: String): FieldValidationResult {
        val value = rawNomorKk.trim()
        return when {
            value.isEmpty() -> FieldValidationResult(false, "Nomor KK warga wajib diisi atau dipilih.")
            !value.all { it.isDigit() } -> FieldValidationResult(false, "Nomor KK hanya boleh berisi angka 0-9.")
            value.length != REQUIRED_ID_LENGTH -> FieldValidationResult(
                false,
                "Nomor KK harus tepat 16 digit (saat ini ${value.length}/16 digit)."
            )
            else -> FieldValidationResult(true)
        }
    }

    fun validateRequiredText(
        value: String,
        fieldLabel: String,
        maxLength: Int
    ): FieldValidationResult {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> FieldValidationResult(false, "$fieldLabel wajib diisi.")
            trimmed.length > maxLength -> FieldValidationResult(false, "$fieldLabel maksimal $maxLength karakter.")
            else -> FieldValidationResult(true)
        }
    }

    fun validateOptionalDate(rawDate: String): FieldValidationResult {
        val trimmed = rawDate.trim()
        if (trimmed.isEmpty()) return FieldValidationResult(true)
        val match = DATE_DD_MM_YYYY_REGEX.matchEntire(trimmed)
            ?: return FieldValidationResult(false, "Gunakan format DD-MM-YYYY (contoh: 17-08-1985).")
        val day = match.groupValues[1].toIntOrNull() ?: 0
        val month = match.groupValues[2].toIntOrNull() ?: 0
        val year = match.groupValues[3].toIntOrNull() ?: 0
        if (month !in 1..12 || day !in 1..31 || year !in 1900..2100) {
            return FieldValidationResult(false, "Tanggal lahir tidak valid (DD-MM-YYYY).")
        }
        return FieldValidationResult(true)
    }
}
