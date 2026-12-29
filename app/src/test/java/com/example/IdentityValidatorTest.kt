package com.example

import com.example.data.model.Household
import com.example.data.model.Resident
import com.example.data.validation.IdentityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentityValidatorTest {

    @Test
    fun validateNomorKk_enforces16DigitsAndUniqueness() {
        val existing = listOf(
            Household(id = "kk1", nomorKk = "3271041205800001")
        )

        assertFalse(IdentityValidator.validateNomorKk("").isValid)
        assertFalse(IdentityValidator.validateNomorKk("327104").isValid)
        assertFalse(IdentityValidator.validateNomorKk("327104120580000A").isValid)
        assertFalse(IdentityValidator.validateNomorKk("3271041205800001", existing).isValid)

        // Editing the same KK should allow keeping its own Nomor KK
        assertTrue(IdentityValidator.validateNomorKk("3271041205800001", existing, "kk1").isValid)
        assertTrue(IdentityValidator.validateNomorKk("3271041205800099", existing).isValid)
    }

    @Test
    fun validateNik_enforces16DigitsAndUniqueness() {
        val existing = listOf(
            Resident(id = "r1", nik = "3271041508820004")
        )

        assertFalse(IdentityValidator.validateNik("").isValid)
        assertFalse(IdentityValidator.validateNik("123456789012345").isValid)
        assertFalse(IdentityValidator.validateNik("3271041508820004", existing).isValid)

        // Editing the same resident allows keeping its own NIK
        assertTrue(IdentityValidator.validateNik("3271041508820004", existing, "r1").isValid)
        assertTrue(IdentityValidator.validateNik("3271041508820099", existing).isValid)
    }

    @Test
    fun normalizeDigits_stripsNonNumericAndCapsAt16() {
        assertEquals("3271041205800001", IdentityValidator.normalizeDigits("3271-0412-0580-0001999"))
    }

    @Test
    fun validateOptionalDate_checksDdMmYyyy() {
        assertTrue(IdentityValidator.validateOptionalDate("").isValid)
        assertTrue(IdentityValidator.validateOptionalDate("15-08-1985").isValid)
        assertFalse(IdentityValidator.validateOptionalDate("1985-08-15").isValid)
        assertFalse(IdentityValidator.validateOptionalDate("35-13-1990").isValid)
    }
}
