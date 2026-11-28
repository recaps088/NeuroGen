package com.vimalchaudhary07.neurogenai.security

import org.junit.Assert.*
import org.junit.Test

class BackupCryptoTest {
    @Test fun encryptedRoundTripAndRandomness() {
        val plain = "Private local record".toByteArray()
        val passphrase = "long test passphrase".toCharArray()
        val first = BackupCrypto.encrypt(plain, passphrase)
        val second = BackupCrypto.encrypt(plain, passphrase)
        assertArrayEquals(plain, BackupCrypto.decrypt(first, passphrase))
        assertFalse(first.contentEquals(second))
        assertFalse(String(first).contains("Private local record"))
    }
    @Test fun wrongPassphraseAndTamperingAreRejected() {
        val passphrase = "long test passphrase".toCharArray()
        val encrypted = BackupCrypto.encrypt(byteArrayOf(1, 2, 3), passphrase)
        assertTrue(runCatching { BackupCrypto.decrypt(encrypted, "wrong passphrase".toCharArray()) }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching { BackupCrypto.decrypt(encrypted, passphrase) }.isFailure)
    }
}
