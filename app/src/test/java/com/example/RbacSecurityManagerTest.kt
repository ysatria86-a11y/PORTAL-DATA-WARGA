package com.example

import com.example.data.model.RbacPermission
import com.example.data.model.RbacPolicy
import com.example.data.model.RbacUserAccount
import com.example.data.model.UserRole
import com.example.data.security.RbacSecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RbacSecurityManagerTest {

    @Test
    fun validatePasswordComplexity_rejectsWeakPasswordsAndAcceptsStrong() {
        assertFalse(RbacSecurityManager.validatePasswordComplexity("Ab12345").isValid) // < 8 chars
        assertFalse(RbacSecurityManager.validatePasswordComplexity("wargart02").isValid) // no uppercase
        assertFalse(RbacSecurityManager.validatePasswordComplexity("WARGART02").isValid) // no lowercase
        assertFalse(RbacSecurityManager.validatePasswordComplexity("WargaKetua").isValid) // no digit

        assertNotNull(RbacSecurityManager.validatePasswordComplexity("abc").errorMessage())

        val valid = RbacSecurityManager.validatePasswordComplexity("WargaRt02")
        assertTrue(valid.isValid)
        assertEquals(4, valid.scoreCount)
        assertNull(valid.errorMessage())
    }

    @Test
    fun hashPassword_andVerifyPassword_usesUniqueSaltsAndConstantTimeComparison() {
        val hashA = RbacSecurityManager.hashPassword("WargaRt02!")
        val hashB = RbacSecurityManager.hashPassword("WargaRt02!")

        assertNotEquals(hashA, hashB)
        assertTrue(hashA.startsWith("pbkdf2_sha256$120000$"))
        assertTrue(RbacSecurityManager.verifyPassword("WargaRt02!", hashA))
        assertTrue(RbacSecurityManager.verifyPassword("WargaRt02!", hashB))
        assertFalse(RbacSecurityManager.verifyPassword("WrongPass1", hashA))
        assertFalse(RbacSecurityManager.verifyPassword("WargaRt02!", "malformed-hash"))
    }

    @Test
    fun accountLockout_detectsActiveLockAndExpiry() {
        val now = 1_700_000_000_000L
        val lockedAccount = RbacUserAccount(
            id = "u1",
            email = "warga@rt02.id",
            failedLoginAttempts = RbacSecurityManager.MAX_FAILED_LOGIN_ATTEMPTS,
            lockedUntilMillis = now + 95_000L
        )
        assertTrue(RbacSecurityManager.isAccountLocked(lockedAccount, now))
        assertEquals(95L, RbacSecurityManager.remainingLockSeconds(lockedAccount, now))

        val afterExpiry = now + 96_000L
        assertFalse(RbacSecurityManager.isAccountLocked(lockedAccount, afterExpiry))
        assertEquals(0L, RbacSecurityManager.remainingLockSeconds(lockedAccount, afterExpiry))
    }

    @Test
    fun resetToken_validatesWithin15MinutesAndRejectsExpiredOrWrongToken() {
        val now = 1_700_000_000_000L
        val (plainToken, tokenHash) = RbacSecurityManager.generateResetToken()
        val account = RbacUserAccount(
            id = "u2",
            email = "bendahara@rt02.id",
            resetTokenHash = tokenHash,
            resetTokenExpiresAtMillis = now + RbacSecurityManager.RESET_TOKEN_TTL_MILLIS
        )

        assertTrue(RbacSecurityManager.verifyResetToken(account, plainToken, now + 60_000L).isSuccess)
        assertTrue(RbacSecurityManager.verifyResetToken(account, "WRONG-TOKEN", now + 60_000L).isFailure)

        val expiredTime = now + RbacSecurityManager.RESET_TOKEN_TTL_MILLIS + 1L
        assertTrue(RbacSecurityManager.verifyResetToken(account, plainToken, expiredTime).isFailure)
    }

    @Test
    fun jwtAndRbacMiddleware_enforcesPermissionsRevocationAndActiveFlag() {
        val now = 1_700_000_000_000L
        val secret = RbacSecurityManager.generateEphemeralJwtSecret()

        // 1. Viewer: boleh layanan warga, dilarang baca registry warga/KK atau edit/hapus data
        val viewerBase = RbacUserAccount(
            id = "viewer-1",
            email = "warga1@rt02.id",
            fullName = "Budi Warga",
            role = UserRole.VIEWER.label,
            isActive = true
        )
        val (viewerJwt, viewerJti) = RbacSecurityManager.issueSessionJwt(viewerBase, secret, now)
        val viewerAccount = viewerBase.copy(activeSessionJti = viewerJti)

        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.VIEW_ANNOUNCEMENTS, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.PAY_DUES, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.SUBMIT_LETTER, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.SUBMIT_COMPLAINT, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.JOIN_AGENDA, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.VIEW_CITIZEN_RECORDS, now + 1000L
            ).isFailure
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                viewerJwt, secret, viewerAccount, RbacPermission.CREATE_DATA, now + 1000L
            ).isFailure
        )

        // 2. Editor: boleh lihat/tambah/edit data, dilarang hapus permanen, kelola user, atau pengaturan sistem
        val editorBase = RbacUserAccount(
            id = "editor-1",
            email = "sekretaris@rt02.id",
            fullName = "Siti Staff",
            role = UserRole.EDITOR.label,
            isActive = true
        )
        val (editorJwt, editorJti) = RbacSecurityManager.issueSessionJwt(editorBase, secret, now)
        val editorAccount = editorBase.copy(activeSessionJti = editorJti)

        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, editorAccount, RbacPermission.EDIT_DATA, now + 1000L
            ).isSuccess
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, editorAccount, RbacPermission.DELETE_DATA, now + 1000L
            ).isFailure
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, editorAccount, RbacPermission.MANAGE_SYSTEM_SETTINGS, now + 1000L
            ).isFailure
        )
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, editorAccount, RbacPermission.MANAGE_USERS, now + 1000L
            ).isFailure
        )

        // 3. Revocation check setelah logout / ganti JTI & status nonaktif
        val revokedEditor = editorAccount.copy(activeSessionJti = "other-jti")
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, revokedEditor, RbacPermission.EDIT_DATA, now + 1000L
            ).isFailure
        )
        val inactiveEditor = editorAccount.copy(isActive = false)
        assertTrue(
            RbacSecurityManager.authorizeRequest(
                editorJwt, secret, inactiveEditor, RbacPermission.EDIT_DATA, now + 1000L
            ).isFailure
        )

        // 4. Admin punya seluruh permission termasuk MANAGE_USERS, BACKUP_RESTORE, VIEW_ACTIVITY_LOGS
        assertEquals(
            RbacPermission.entries.toSet(),
            RbacPolicy.permissionsFor(UserRole.ADMIN)
        )
    }
}
