package com.vimalchaudhary07.neurogenai.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object PinHasher {
    private const val VERSION = "pbkdf2-v1"
    private const val ITERATIONS = 600_000
    private val random = SecureRandom()

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it in '0'..'9' }

    fun hash(pin: String): String {
        require(isValidPin(pin)) { "PIN must contain four digits." }
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val digest = derive(pin, salt)
        return listOf(VERSION, Base64.getEncoder().encodeToString(salt),
            Base64.getEncoder().encodeToString(digest)).joinToString(":")
    }

    fun isLegacy(stored: String): Boolean = stored.matches(Regex("[a-f0-9]{64}"))

    fun verify(pin: String, stored: String): Boolean {
        if (!isValidPin(pin)) return false
        return try {
            if (isLegacy(stored)) {
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(pin.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                MessageDigest.isEqual(digest.toByteArray(), stored.toByteArray())
            } else {
                val parts = stored.split(":")
                if (parts.size != 3 || parts[0] != VERSION) return false
                val salt = Base64.getDecoder().decode(parts[1])
                val expected = Base64.getDecoder().decode(parts[2])
                if (salt.size != 16 || expected.size != 32) return false
                MessageDigest.isEqual(derive(pin, salt), expected)
            }
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

/** Persistent failed-attempt count is stored by the preferences manager. */
internal object PinRetryPolicy {
    fun delayMillis(failures: Int): Long {
        if (failures < 5) return 0L
        return (30_000L shl (failures - 5).coerceIn(0, 6)).coerceAtMost(15 * 60_000L)
    }
}
