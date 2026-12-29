package com.example.data.security

import com.example.data.model.RbacPermission
import com.example.data.model.RbacPolicy
import com.example.data.model.RbacUserAccount
import com.example.data.model.UserRole
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class PasswordValidationResult(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean
) {
    val isValid: Boolean
        get() = hasMinLength && hasUppercase && hasLowercase && hasDigit

    val scoreCount: Int
        get() = listOf(hasMinLength, hasUppercase, hasLowercase, hasDigit).count { it }

    fun errorMessage(): String? {
        if (isValid) return null
        val missing = buildList {
            if (!hasMinLength) add("minimal 8 karakter")
            if (!hasUppercase) add("huruf besar (A-Z)")
            if (!hasLowercase) add("huruf kecil (a-z)")
            if (!hasDigit) add("angka (0-9)")
        }
        return "Password harus memenuhi kriteria keamanan: ${missing.joinToString(", ")}."
    }
}

data class JwtClaims(
    val sub: String,
    val email: String,
    val fullName: String,
    val role: UserRole,
    val jti: String,
    val iatMillis: Long,
    val expMillis: Long
)

object RbacSecurityManager {
    const val MIN_PASSWORD_LENGTH = 8
    const val PBKDF2_ITERATIONS = 120_000
    const val PBKDF2_KEY_BITS = 256
    const val MAX_FAILED_LOGIN_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MILLIS = 10L * 60L * 1000L // 10 menit
    const val RESET_TOKEN_TTL_MILLIS = 15L * 60L * 1000L // 15 menit
    const val JWT_SESSION_TTL_MILLIS = 8L * 60L * 60L * 1000L // 8 jam

    private const val HASH_PREFIX = "pbkdf2_sha256"
    private val secureRandom = SecureRandom()

    fun generateEphemeralJwtSecret(): ByteArray =
        ByteArray(32).also { secureRandom.nextBytes(it) }

    fun validatePasswordComplexity(password: String): PasswordValidationResult {
        return PasswordValidationResult(
            hasMinLength = password.length >= MIN_PASSWORD_LENGTH,
            hasUppercase = password.any { it in 'A'..'Z' },
            hasLowercase = password.any { it in 'a'..'z' },
            hasDigit = password.any { it in '0'..'9' }
        )
    }

    /**
     * Menghasilkan hash password menggunakan PBKDF2-HMAC-SHA256 (120.000 iterasi + 16-byte random salt).
     * Di server Node.js/backend produksi (lihat docs/rbac-spec/rbac-server.ts), fungsi ini setara dengan Argon2id / bcrypt.
     */
    fun hashPassword(rawPassword: String): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val derived = derivePbkdf2(rawPassword, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return "$HASH_PREFIX$$PBKDF2_ITERATIONS$${encodeBase64Url(salt)}$${encodeBase64Url(derived)}"
    }

    /**
     * Verifikasi password menggunakan perbandingan constant-time untuk mencegah timing attack.
     */
    fun verifyPassword(rawPassword: String, storedHash: String): Boolean {
        if (storedHash.isBlank() || rawPassword.isEmpty()) return false
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != HASH_PREFIX) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 10_000) return false
        val salt = decodeBase64Url(parts[2]) ?: return false
        val expected = decodeBase64Url(parts[3]) ?: return false
        val actual = derivePbkdf2(rawPassword, salt, iterations, expected.size * 8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun isAccountLocked(account: RbacUserAccount, nowMillis: Long = System.currentTimeMillis()): Boolean =
        account.lockedUntilMillis > nowMillis

    fun remainingLockSeconds(account: RbacUserAccount, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = account.lockedUntilMillis - nowMillis
        return if (diff > 0L) (diff + 999L) / 1000L else 0L
    }

    /**
     * Menghasilkan token reset password acak (berlaku 15 menit) dan hash SHA-256 untuk disimpan di database.
     */
    fun generateResetToken(): Pair<String, String> {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val plain = buildString(10) {
            repeat(10) { idx ->
                if (idx == 5) append('-')
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
        return plain to sha256Hex(plain.uppercase())
    }

    fun hashToken(rawToken: String): String =
        sha256Hex(rawToken.trim().uppercase())

    fun verifyResetToken(
        account: RbacUserAccount,
        candidateToken: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Unit> {
        if (account.resetTokenHash.isBlank() || account.resetTokenExpiresAtMillis <= 0L) {
            return Result.failure(IllegalArgumentException("Tidak ada permintaan reset password aktif."))
        }
        if (nowMillis > account.resetTokenExpiresAtMillis) {
            return Result.failure(IllegalArgumentException("Token reset sudah kedaluwarsa (batas 15 menit)."))
        }
        val candidateHash = hashToken(candidateToken).toByteArray(Charsets.UTF_8)
        val storedBytes = account.resetTokenHash.toByteArray(Charsets.UTF_8)
        return if (MessageDigest.isEqual(candidateHash, storedBytes)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Token reset password tidak cocok."))
        }
    }

    fun generateSessionJti(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return encodeBase64Url(bytes)
    }

    /**
     * Menerbitkan token JWT bertanda tangan HMAC-SHA256 (HS256) untuk sesi RBAC.
     */
    fun issueSessionJwt(
        account: RbacUserAccount,
        secretBytes: ByteArray,
        nowMillis: Long = System.currentTimeMillis(),
        jti: String = generateSessionJti()
    ): Pair<String, String> {
        val headerJson = """{"alg":"HS256","typ":"JWT"}"""
        val expMillis = nowMillis + JWT_SESSION_TTL_MILLIS
        val payloadJson = buildString {
            append('{')
            append("\"sub\":\"").append(escapeJson(account.id.ifBlank { account.email })).append("\",")
            append("\"email\":\"").append(escapeJson(account.email)).append("\",")
            append("\"name\":\"").append(escapeJson(account.fullName)).append("\",")
            append("\"role\":\"").append(account.roleEnum().code).append("\",")
            append("\"jti\":\"").append(escapeJson(jti)).append("\",")
            append("\"iat\":").append(nowMillis).append(',')
            append("\"exp\":").append(expMillis)
            append('}')
        }
        val headerB64 = encodeBase64Url(headerJson.toByteArray(Charsets.UTF_8))
        val payloadB64 = encodeBase64Url(payloadJson.toByteArray(Charsets.UTF_8))
        val signingInput = "$headerB64.$payloadB64"
        val signatureB64 = encodeBase64Url(hmacSha256(signingInput.toByteArray(Charsets.UTF_8), secretBytes))
        return "$signingInput.$signatureB64" to jti
    }

    /**
     * Middleware verifikasi JWT: memeriksa struktur, tanda tangan HMAC-SHA256, dan masa berlaku token.
     */
    fun verifySessionJwt(
        token: String,
        secretBytes: ByteArray,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<JwtClaims> {
        val segments = token.split(".")
        if (segments.size != 3) {
            return Result.failure(SecurityException("Format token JWT tidak valid."))
        }
        val signingInput = "${segments[0]}.${segments[1]}"
        val actualSig = decodeBase64Url(segments[2])
            ?: return Result.failure(SecurityException("Signature token JWT rusak."))
        val expectedSig = hmacSha256(signingInput.toByteArray(Charsets.UTF_8), secretBytes)
        if (!MessageDigest.isEqual(actualSig, expectedSig)) {
            return Result.failure(SecurityException("Tanda tangan JWT tidak sah."))
        }
        val payloadBytes = decodeBase64Url(segments[1])
            ?: return Result.failure(SecurityException("Payload JWT tidak dapat didekode."))
        val payloadText = String(payloadBytes, Charsets.UTF_8)
        val claimsMap = parseFlatJsonObject(payloadText)
            ?: return Result.failure(SecurityException("Klaim JWT tidak valid."))

        val sub = claimsMap["sub"].orEmpty()
        val email = claimsMap["email"].orEmpty()
        val name = claimsMap["name"].orEmpty()
        val role = UserRole.fromLabel(claimsMap["role"])
        val jti = claimsMap["jti"].orEmpty()
        val iat = claimsMap["iat"]?.toLongOrNull() ?: 0L
        val exp = claimsMap["exp"]?.toLongOrNull() ?: 0L

        if (sub.isBlank() || jti.isBlank() || exp <= nowMillis) {
            return Result.failure(SecurityException("Sesi JWT telah kedaluwarsa. Silakan login ulang."))
        }
        return Result.success(
            JwtClaims(
                sub = sub,
                email = email,
                fullName = name,
                role = role,
                jti = jti,
                iatMillis = iat,
                expMillis = exp
            )
        )
    }

    /**
     * Middleware otorisasi RBAC: memverifikasi JWT, kecocokan JTI sesi aktif (revocation check),
     * status aktif akun, serta kepemilikan permission yang dibutuhkan.
     */
    fun authorizeRequest(
        token: String,
        secretBytes: ByteArray,
        activeAccount: RbacUserAccount?,
        requiredPermission: RbacPermission,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<JwtClaims> {
        val claims = verifySessionJwt(token, secretBytes, nowMillis).getOrElse {
            return Result.failure(it)
        }
        if (activeAccount != null) {
            if (!activeAccount.isActive) {
                return Result.failure(SecurityException("Akun dinonaktifkan oleh Admin."))
            }
            if (activeAccount.activeSessionJti.isNotBlank() && activeAccount.activeSessionJti != claims.jti) {
                return Result.failure(SecurityException("Sesi telah diakhiri (logout). Silakan login kembali."))
            }
        }
        val effectiveRole = activeAccount?.roleEnum() ?: claims.role
        if (!RbacPolicy.hasPermission(effectiveRole, requiredPermission)) {
            return Result.failure(
                SecurityException(
                    "Akses ditolak: Role ${effectiveRole.badgeLabel} tidak memiliki izin '${requiredPermission.label}'."
                )
            )
        }
        return Result.success(claims.copy(role = effectiveRole))
    }

    private fun derivePbkdf2(password: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun hmacSha256(data: ByteArray, secretBytes: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretBytes, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun sha256Hex(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun escapeJson(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun parseFlatJsonObject(json: String): Map<String, String>? {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        val result = linkedMapOf<String, String>()
        var idx = 1
        val len = trimmed.length - 1
        while (idx < len) {
            while (idx < len && (trimmed[idx].isWhitespace() || trimmed[idx] == ',')) idx++
            if (idx >= len) break
            if (trimmed[idx] != '"') return null
            val (key, afterKey) = readJsonString(trimmed, idx) ?: return null
            idx = afterKey
            while (idx < len && trimmed[idx].isWhitespace()) idx++
            if (idx >= len || trimmed[idx] != ':') return null
            idx++
            while (idx < len && trimmed[idx].isWhitespace()) idx++
            if (idx >= len) return null
            if (trimmed[idx] == '"') {
                val (value, afterVal) = readJsonString(trimmed, idx) ?: return null
                result[key] = value
                idx = afterVal
            } else {
                val start = idx
                while (idx < len && trimmed[idx] != ',' && !trimmed[idx].isWhitespace()) idx++
                result[key] = trimmed.substring(start, idx)
            }
        }
        return result
    }

    private fun readJsonString(src: String, startQuoteIdx: Int): Pair<String, Int>? {
        var i = startQuoteIdx + 1
        val sb = StringBuilder()
        while (i < src.length) {
            val ch = src[i++]
            when (ch) {
                '"' -> return sb.toString() to i
                '\\' -> {
                    if (i >= src.length) return null
                    when (val esc = src[i++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        return null
    }

    private const val B64_URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun encodeBase64Url(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

            sb.append(B64_URL_ALPHABET[b0 ushr 2])
            sb.append(B64_URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                sb.append(B64_URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                sb.append(B64_URL_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return sb.toString()
    }

    fun decodeBase64Url(encoded: String): ByteArray? {
        if (encoded.isEmpty()) return ByteArray(0)
        val clean = encoded.trimEnd('=')
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i < clean.length) {
            val c0 = B64_URL_ALPHABET.indexOf(clean[i])
            val c1 = if (i + 1 < clean.length) B64_URL_ALPHABET.indexOf(clean[i + 1]) else -1
            if (c0 < 0 || c1 < 0) return null
            val c2 = if (i + 2 < clean.length) B64_URL_ALPHABET.indexOf(clean[i + 2]) else -1
            val c3 = if (i + 3 < clean.length) B64_URL_ALPHABET.indexOf(clean[i + 3]) else -1
            if (i + 2 < clean.length && c2 < 0) return null
            if (i + 3 < clean.length && c3 < 0) return null

            out.add(((c0 shl 2) or (c1 ushr 4)).toByte())
            if (c2 >= 0) {
                out.add((((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte())
            }
            if (c3 >= 0) {
                out.add((((c2 and 0x03) shl 6) or c3).toByte())
            }
            i += 4
        }
        return out.toByteArray()
    }
}
