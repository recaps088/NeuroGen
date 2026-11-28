package com.vimalchaudhary07.neurogenai.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned authenticated backup envelope; no plaintext export is ever written to storage. */
internal object BackupCrypto {
    private val magic = "NGBACK01".toByteArray(Charsets.US_ASCII)
    private const val SALT_SIZE = 16
    private const val NONCE_SIZE = 12
    private const val TAG_SIZE = 16
    private const val ITERATIONS = 600_000
    const val MAX_PLAINTEXT = 32 * 1024 * 1024
    val maxEnvelopeSize = MAX_PLAINTEXT + magic.size + SALT_SIZE + NONCE_SIZE + TAG_SIZE

    fun encrypt(plaintext: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 12) { "Use a backup passphrase with at least 12 characters." }
        require(plaintext.size <= MAX_PLAINTEXT) { "Backup exceeds the supported size." }
        val random = SecureRandom()
        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
        val header = magic + salt + nonce
        val key = derive(password, salt)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            cipher.updateAAD(header)
            return header + cipher.doFinal(plaintext)
        } finally { key.fill(0) }
    }

    fun decrypt(envelope: ByteArray, password: CharArray): ByteArray {
        val headerSize = magic.size + SALT_SIZE + NONCE_SIZE
        require(envelope.size in (headerSize + TAG_SIZE)..maxEnvelopeSize) { "Invalid backup size." }
        require(MessageDigest.isEqual(envelope.copyOfRange(0, magic.size), magic)) { "Unrecognized backup format." }
        val salt = envelope.copyOfRange(magic.size, magic.size + SALT_SIZE)
        val nonce = envelope.copyOfRange(magic.size + SALT_SIZE, headerSize)
        val key = derive(password, salt)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            cipher.updateAAD(envelope.copyOfRange(0, headerSize))
            return cipher.doFinal(envelope, headerSize, envelope.size - headerSize)
        } finally { key.fill(0) }
    }

    private fun derive(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}
