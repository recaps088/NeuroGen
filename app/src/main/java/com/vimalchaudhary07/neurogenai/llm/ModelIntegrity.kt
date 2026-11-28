package com.vimalchaudhary07.neurogenai.llm

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Detects local file changes and incomplete transfers. A local digest is not publisher authentication. */
internal object ModelIntegrity {
    fun sha256(input: InputStream, checkpoint: () -> Unit = {}): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(128 * 1024)
        while (true) {
            checkpoint()
            val count = input.read(buffer)
            if (count < 0) break
            if (count > 0) digest.update(buffer, 0, count)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun matches(file: File, expected: String, checkpoint: () -> Unit = {}): Boolean {
        if (!expected.matches(Regex("[0-9a-f]{64}")) || !file.isFile) return false
        val actual = file.inputStream().use { sha256(it, checkpoint) }
        return MessageDigest.isEqual(actual.toByteArray(Charsets.US_ASCII), expected.toByteArray(Charsets.US_ASCII))
    }
}
