package com.omnichat.app.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Result of verifying a user-entered PIN against a stored hash.
 */
sealed interface PasscodeCheckResult {
    data class Match(val needsUpgrade: Boolean) : PasscodeCheckResult
    data object Mismatch : PasscodeCheckResult
}

/**
 * Pure-JVM, per-PIN salted PBKDF2-HMAC-SHA256 passcode hasher with constant-time comparison
 * and transparent verification of legacy milestone-17 static-salt SHA-256 hashes.
 */
object PasscodeHasher {
    private const val PBKDF2_PREFIX = "pbkdf2"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val LEGACY_STATIC_SALT_PREFIX = "luma_pin_salt_v1:"

    private val secureRandom = SecureRandom()

    fun hash(pin: String): String {
        val clean = pin.trim()
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = derivePbkdf2(clean, salt, ITERATIONS)
        val enc = Base64.getEncoder()
        return "$PBKDF2_PREFIX\$$ITERATIONS\$${enc.encodeToString(salt)}\$${enc.encodeToString(derived)}"
    }

    fun verify(pin: String, storedHash: String): PasscodeCheckResult {
        val clean = pin.trim()
        if (storedHash.startsWith("$PBKDF2_PREFIX\$")) {
            val parts = storedHash.split('$')
            if (parts.size != 4) return PasscodeCheckResult.Mismatch
            val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return PasscodeCheckResult.Mismatch
            val dec = Base64.getDecoder()
            val salt = runCatching { dec.decode(parts[2]) }.getOrNull() ?: return PasscodeCheckResult.Mismatch
            val expected = runCatching { dec.decode(parts[3]) }.getOrNull() ?: return PasscodeCheckResult.Mismatch
            val actual = derivePbkdf2(clean, salt, iterations)
            return if (MessageDigest.isEqual(expected, actual)) {
                PasscodeCheckResult.Match(needsUpgrade = iterations < ITERATIONS)
            } else {
                PasscodeCheckResult.Mismatch
            }
        }

        // Legacy fallback: 64-char hex SHA-256("luma_pin_salt_v1:$pin")
        val legacyExpected = legacySha256Hex(clean).toByteArray(Charsets.UTF_8)
        val storedBytes = storedHash.toByteArray(Charsets.UTF_8)
        return if (MessageDigest.isEqual(legacyExpected, storedBytes)) {
            PasscodeCheckResult.Match(needsUpgrade = true)
        } else {
            PasscodeCheckResult.Mismatch
        }
    }

    internal fun legacySha256Hex(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$LEGACY_STATIC_SALT_PREFIX${pin.trim()}".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun derivePbkdf2(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
